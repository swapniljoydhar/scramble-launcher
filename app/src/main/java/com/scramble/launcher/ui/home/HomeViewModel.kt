package com.scramble.launcher.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.prefs.HomeFolderStore
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.geometry.GeometryEngine
import com.scramble.launcher.domain.geometry.SessionManager
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.DefaultDockApps
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.placement.PlacementOps
import com.scramble.launcher.domain.repo.AppRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Outcome of a long-press folder/home edit, so the screen can adjust its overlays. */
sealed interface HomeEditResult {
    data class FolderUpdated(val folder: HomeFolder) : HomeEditResult
    data object FolderClosed : HomeEditResult
    data object HiddenToggled : HomeEditResult
}

/**
 * Single owner of home-screen state. Every grid edit goes through [PlacementOps] (pure,
 * unit-tested) and is applied optimistically: state updates first, the database write follows
 * in the background, and a failed write rolls the state back with a message instead of
 * diverging silently.
 *
 * The placement pipeline reproduces, step for step, the logic that used to live in the home
 * screen's LaunchedEffect blocks: prune hidden packages of uninstalled apps, drop overrides on
 * a new session, generate a layout when the seed has none, keep folder cells reserved, backfill
 * missing apps, and seed first-run dock defaults.
 */
class HomeViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val app = application as ScrambleApplication
    private val appRepository: AppRepository = app.getAppRepository()
    private val prefs: PreferencesRepository = app.getPreferencesRepository()
    private val sessionManager: SessionManager = app.getSessionManager()
    private val folderStore = HomeFolderStore(application)

    data class HomeUiState(
        val apps: List<AppInfo> = emptyList(),
        val homeApps: List<AppInfo> = emptyList(),
        val effectivePlacements: List<Placement> = emptyList(),
        val folders: List<HomeFolder> = emptyList(),
        val hiddenHomePackages: Set<String> = emptySet(),
        val anchors: List<Anchor> = emptyList(),
        val grayscaleEnabled: Boolean = false,
        val sessionSeed: Long = 0L,
        val packagesWithUnread: Set<String> = emptySet(),
        val iconSizeDp: Int = 48,
        val timeUse24h: Boolean = true,
        val iconPack: String = "",
        val iconPackPackage: String = "",
        val dockApps: List<AppInfo> = emptyList(),
        val handedness: GeometryEngine.Handedness = GeometryEngine.Handedness.RIGHT,
        val pageCount: Int = 1
    )

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        // Settings the header renders must follow their toggles live: the pipeline only
        // re-assembles on session changes, so a first() there would pin these forever.
        viewModelScope.launch { prefs.timeUse24h.collect { v -> _state.value = _state.value.copy(timeUse24h = v) } }
        viewModelScope.launch { prefs.iconSizeDp.collect { s -> _state.value = _state.value.copy(iconSizeDp = s) } }
    }

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    fun consumeSaveError() {
        _saveError.value = null
    }

    private val _screenMetrics = MutableStateFlow<GeometryEngine.ScreenMetrics?>(null)
    private val _folders = MutableStateFlow(folderStore.load())
    private val _hiddenPackages = MutableStateFlow(folderStore.loadHiddenHomePackages())
    private val _overrides = MutableStateFlow<Map<String, Placement>>(emptyMap())
    private val _generated = MutableStateFlow<List<Placement>>(emptyList())

    private val pipelineMutex = Mutex()
    private var lastSeed = Long.MIN_VALUE

    /** Fan-in trigger: any input change re-runs the idempotent pipeline, coalescing bursts. */
    private val pipelineTriggers = MutableSharedFlow<Unit>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val sessionSeed: StateFlow<Long> = sessionManager.sessionSeedLiveData
        .asFlow()
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, sessionManager.getCurrentSeed())

    init {
        viewModelScope.launch {
            listOf(
                appRepository.personalApps,
                sessionSeed,
                appRepository.anchors,
                prefs.iconSizeDp,
                prefs.iconPack,
                prefs.iconPackPackage,
                prefs.dockApps,
                prefs.grayscaleEnabled,
                prefs.handedness,
                appRepository.packagesWithUnreadNotifications,
                _folders,
                _hiddenPackages,
                _overrides,
                _generated,
                _screenMetrics.filterNotNull()
            ).forEach { flow ->
                viewModelScope.launch { flow.collect { pipelineTriggers.tryEmit(Unit) } }
            }
            pipelineTriggers.collect { runPipelineAndAssemble() }
        }
    }

    fun onScreenMetrics(metrics: GeometryEngine.ScreenMetrics) {
        if (_screenMetrics.value != metrics) _screenMetrics.value = metrics
    }

    // --- placement pipeline -------------------------------------------------

    // This fan-in pipeline includes placement generation, list sorting, and preference
    // assembly. Keep all of it off Main so a session seed never stalls pager input.
    private suspend fun runPipelineAndAssemble() = pipelineMutex.withLock {
        withContext(Dispatchers.Default) {
        val seed = sessionSeed.value
        val apps = appRepository.personalApps.first()
        val anchors = appRepository.anchors.first()
        val metrics = _screenMetrics.value
        var placements = appRepository.placementsForSeed(seed).first()
        val folders = _folders.value
        var hidden = _hiddenPackages.value
        var overrides = _overrides.value
        var generated = _generated.value

        // 1. Prune hidden packages for apps that are no longer installed.
        val installed = apps.mapTo(mutableSetOf()) { it.packageName }
        val retainedHidden = retainInstalledHiddenPackages(hidden, installed)
        if (retainedHidden != hidden) {
            hidden = retainedHidden
            _hiddenPackages.value = retainedHidden
            folderStore.saveHiddenHomePackages(retainedHidden)
        }

        // 2. A new session drops manual placement overrides.
        if (seed != lastSeed) {
            lastSeed = seed
            if (overrides.isNotEmpty()) {
                overrides = emptyMap()
                _overrides.value = overrides
            }
        }

        // 3. Generate a fresh layout when the database has none for this seed.
        if (placements.isEmpty() && apps.isNotEmpty() && metrics != null) {
            val engine = app.getGeometryEngine()
            val anchorPackages = anchors.map { it.packageName }.toSet()
            val oldAnchorPositions = appRepository.getPlacementsForPackages(anchorPackages.toList())
            val allPackages = apps.map { it.packageName }
            val anchorPackagesInOrder = anchors.map { it.packageName }
            val raw = if (appRepository.hasAnyPlacements()) {
                engine.generatePlacements(
                    allPackages,
                    anchorPackagesInOrder,
                    engine.computeZones(metrics),
                    seed
                )
            } else {
                engine.generateFamiliarPlacements(allPackages, anchorPackagesInOrder, seed)
            }
            val preserved =
                PlacementOps.preserveAnchorPositions(raw, anchorPackages, oldAnchorPositions, seed)
            val withFolders = PlacementOps.reserveFolderCells(preserved, folders)
            generated = withFolders
            _generated.value = withFolders
            appRepository.savePlacements(withFolders, seed)
        } else if (placements.isNotEmpty() && generated.isNotEmpty()) {
            generated = emptyList()
            _generated.value = generated
        }

        // 4. Keep folder cells reserved.
        if (placements.isNotEmpty()) {
            val reserved = PlacementOps.reserveFolderCells(placements, folders)
            if (reserved != placements) {
                overrides = reserved.associateBy { it.packageName }
                _overrides.value = overrides
                appRepository.savePlacements(reserved, seed)
            }
        }

        // 5. Backfill placements for apps that went missing.
        if (placements.isNotEmpty() && apps.isNotEmpty()) {
            val missing = apps.filterNot { app -> placements.any { it.packageName == app.packageName } }
            if (missing.isNotEmpty()) {
                val additions = PlacementOps.fillMissingPlacements(
                    missing.sortedBy { it.label.lowercase() }.map { it.packageName },
                    placements,
                    folders,
                    seed
                )
                if (additions.isNotEmpty()) {
                    placements = (placements + additions).distinctBy { it.packageName }
                    appRepository.savePlacements(additions, seed)
                }
            }
        }

        // 6. Repair anchors after backfill too: a newly pinned app may have had no saved
        // placement and just received a cold placement above. It must reach page zero's hot
        // zone in this same pipeline pass, without waiting for another database event.
        if (placements.isNotEmpty() && anchors.isNotEmpty()) {
            val repinned = PlacementOps.repinStrandedAnchors(
                placements, folders, anchors.map { it.packageName }, seed
            )
            if (repinned != placements) {
                placements = repinned
                appRepository.savePlacements(repinned, seed)
            }
        }

        // 7. First-run dock defaults.
        if (apps.isNotEmpty()) prefs.initializeDockAppsIfMissing(DefaultDockApps.select(apps))

            assemble(seed, apps, anchors, placements, folders, hidden, overrides, generated)
        }
    }

    private suspend fun assemble(
        seed: Long,
        apps: List<AppInfo>,
        anchors: List<Anchor>,
        placements: List<Placement>,
        folders: List<HomeFolder>,
        hidden: Set<String>,
        overrides: Map<String, Placement>,
        generated: List<Placement>
    ) {
        val homeApps = visibleHomeApps(apps, hidden)
        val visibleAnchorCount = anchors.count { it.packageName !in hidden }
        val appPageCount = if (visibleAnchorCount == 0) 1 else
            1 + ((homeApps.size - visibleAnchorCount).coerceAtLeast(0) + 19) / 20
        val savedPageCount = maxOf(
            placements.maxOfOrNull { it.page + 1 } ?: 1,
            generated.maxOfOrNull { it.page + 1 } ?: 1,
            overrides.values.maxOfOrNull { it.page + 1 } ?: 1
        ).coerceAtLeast(1)
        val folderPageCount = (folders.maxOfOrNull { it.page + 1 } ?: 1).coerceAtLeast(1)
        val dockPackageNames = prefs.dockApps.first()
        val effective = (if (placements.isNotEmpty()) {
            val currentPackages = apps.mapTo(mutableSetOf()) { it.packageName }
            placements.filter { it.packageName in currentPackages }
        } else {
            generated
        }).map { overrides[it.packageName] ?: it }

        _state.value = HomeUiState(
            apps = apps,
            homeApps = homeApps,
            effectivePlacements = effective,
            folders = folders,
            hiddenHomePackages = hidden,
            anchors = anchors,
            grayscaleEnabled = prefs.grayscaleEnabled.first(),
            sessionSeed = seed,
            packagesWithUnread = appRepository.packagesWithUnreadNotifications.first(),
            iconSizeDp = prefs.iconSizeDp.first(),
            iconPack = prefs.iconPack.first(),
            iconPackPackage = prefs.iconPackPackage.first(),
            timeUse24h = prefs.timeUse24h.first(),
            dockApps = dockPackageNames.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } },
            handedness = prefs.handedness.first(),
            pageCount = maxOf(appPageCount, savedPageCount, folderPageCount)
        )
    }

    // --- grid edits (optimistic, rolled back on failure) ----------------------

    private fun effectivePlacements(): List<Placement> = _state.value.effectivePlacements

    private fun applyPlacementChange(before: List<Placement>, after: List<Placement>) {
        if (after == before) return
        val previousOverrides = _overrides.value
        _overrides.value = after.associateBy { it.packageName }
        val seed = _state.value.sessionSeed
        viewModelScope.launch {
            try {
                val beforeMap = before.associateBy { it.packageName }
                val changed = after.filter { beforeMap[it.packageName] != it }
                if (changed.isNotEmpty()) appRepository.savePlacements(changed, seed)
            } catch (e: Exception) {
                _overrides.value = previousOverrides
                _saveError.value = "Couldn't save that layout change"
            }
        }
    }

    fun swapApps(first: AppInfo, second: AppInfo) {
        val before = effectivePlacements()
        applyPlacementChange(before, PlacementOps.swap(before, first.packageName, second.packageName))
    }

    fun moveAppToCell(app: AppInfo, page: Int, row: Int, col: Int) {
        val before = effectivePlacements()
        PlacementOps.moveToCell(before, _state.value.folders, app.packageName, page, row, col)
            ?.let { applyPlacementChange(before, it) }
    }

    /**
     * Move an app to the nearest free cell on an adjacent page. Returns the page it moved to
     * so the screen can animate the pager, or null when nothing moved.
     */
    fun moveAppAcrossPages(app: AppInfo, direction: Int): Int? {
        val state = _state.value
        val current = state.effectivePlacements.firstOrNull { it.packageName == app.packageName } ?: return null
        val lastPage = maxOf(
            state.effectivePlacements.maxOfOrNull { it.page } ?: 0,
            state.folders.maxOfOrNull { it.page } ?: 0
        )
        val page = (current.page + direction).coerceIn(0, lastPage + 1)
        if (page == current.page) return null
        val occupied = state.effectivePlacements
            .filter { it.packageName != app.packageName && it.page == page }
            .mapTo(mutableSetOf()) { it.row.coerceIn(0, 4) * 4 + it.col.coerceIn(0, 3) }
        state.folders.filter { it.page == page }.forEach {
            occupied += it.row.coerceIn(0, 4) * 4 + it.col.coerceIn(0, 3)
        }
        val cell = (0 until PlacementOps.CELLS_PER_PAGE).firstOrNull { it !in occupied } ?: return null
        moveAppToCell(app, page, cell / PlacementOps.GRID_COLS, cell % PlacementOps.GRID_COLS)
        return page
    }

    fun createFolder(first: AppInfo, second: AppInfo, currentPage: Int): HomeFolder {
        val state = _state.value
        val target = state.effectivePlacements.find { it.packageName == second.packageName }
        val folder = HomeFolder(
            id = java.util.UUID.randomUUID().toString(),
            name = "Folder",
            packageNames = listOf(first.packageName, second.packageName).distinct(),
            page = target?.page ?: currentPage.coerceAtLeast(1),
            row = target?.row ?: 0,
            col = target?.col ?: 0
        )
        updateFolders(
            state.folders.filterNot { existing ->
                existing.packageNames.any(folder.packageNames::contains)
            } + folder
        )
        return folder
    }

    fun moveFolderToPage(folderId: String, targetPage: Int): HomeFolder? {
        val snapshot = _state.value
        val folder = snapshot.folders.firstOrNull { it.id == folderId } ?: return null
        val destination = targetPage.coerceAtLeast(0)
        if (folder.page == destination) return folder
        val cell = firstFreeFolderCell(destination, snapshot.effectivePlacements, snapshot.folders, folder)
            ?: return null
        val moved = folder.copy(page = destination, row = cell.first, col = cell.second)
        updateFolders(snapshot.folders.map { if (it.id == folderId) moved else it })
        return moved
    }

    fun addAppToFolder(app: AppInfo, folder: HomeFolder) {
        if (app.packageName in folder.packageNames) return
        updateFolders(
            _state.value.folders.mapNotNull { existing ->
                when {
                    existing.id == folder.id ->
                        existing.copy(packageNames = existing.packageNames + app.packageName)
                    app.packageName in existing.packageNames -> {
                        val remaining = existing.packageNames - app.packageName
                        if (remaining.size > 1) existing.copy(packageNames = remaining) else null
                    }
                    else -> existing
                }
            }
        )
    }

    fun deleteFolder(folder: HomeFolder) {
        val state = _state.value
        val members = state.apps.filter { it.packageName in folder.packageNames }
        val memberPackages = folder.packageNames.toSet()
        val released = PlacementOps.releaseFolderMembers(
            state.effectivePlacements,
            state.folders,
            folder,
            members.map { it.packageName },
            state.sessionSeed
        )
        val updated = (state.effectivePlacements.filterNot { it.packageName in memberPackages } + released)
            .distinctBy { it.packageName }
        applyPlacementChange(state.effectivePlacements, updated)
        updateFolders(state.folders.filterNot { it.id == folder.id })
    }

    fun renameFolder(folder: HomeFolder, name: String) {
        val renamed = folder.copy(name = name.trim().ifBlank { "Folder" })
        updateFolders(_state.value.folders.map { if (it.id == renamed.id) renamed else it })
    }

    fun setFolderGrayscale(folder: HomeFolder, enabled: Boolean) {
        val updated = folder.copy(grayscaleEnabled = enabled)
        updateFolders(_state.value.folders.map { if (it.id == updated.id) updated else it })
    }

    /**
     * Long-press menu edit: remove an app from its open folder (closing the folder when fewer
     * than two members remain and re-reserving cells), or toggle the app's home visibility.
     */
    fun removeFromFolderOrToggleHome(app: AppInfo, openFolder: HomeFolder?): HomeEditResult {
        val state = _state.value
        val folder = openFolder?.takeIf { app.packageName in it.packageNames }
        if (folder != null) {
            val remainingPackages = folder.packageNames - app.packageName
            val updatedFolders = if (remainingPackages.size >= 2) {
                state.folders.map { existing ->
                    if (existing.id == folder.id) existing.copy(packageNames = remainingPackages) else existing
                }
            } else {
                state.folders.filterNot { it.id == folder.id }
            }
            updateFolders(updatedFolders)
            val restored = PlacementOps.reserveFolderCells(state.effectivePlacements, updatedFolders)
            val previousOverrides = _overrides.value
            _overrides.value = restored.associateBy { it.packageName }
            val seed = state.sessionSeed
            viewModelScope.launch {
                try {
                    appRepository.savePlacements(restored, seed)
                } catch (e: Exception) {
                    _overrides.value = previousOverrides
                    _saveError.value = "Couldn't save that layout change"
                }
            }
            return if (remainingPackages.size < 2) {
                HomeEditResult.FolderClosed
            } else {
                HomeEditResult.FolderUpdated(folder.copy(packageNames = remainingPackages))
            }
        }
        val hidden = if (app.packageName in state.hiddenHomePackages) {
            state.hiddenHomePackages - app.packageName
        } else {
            state.hiddenHomePackages + app.packageName
        }
        _hiddenPackages.value = hidden
        folderStore.saveHiddenHomePackages(hidden)
        return HomeEditResult.HiddenToggled
    }

    private fun updateFolders(folders: List<HomeFolder>) {
        _folders.value = folders
        folderStore.save(folders)
    }
}

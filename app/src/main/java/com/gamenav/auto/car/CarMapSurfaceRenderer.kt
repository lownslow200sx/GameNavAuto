package com.gamenav.auto.car

import android.app.Presentation
import android.content.Context
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.widget.FrameLayout
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.gamenav.auto.GameNavApplication
import com.gamenav.auto.map.MapSceneController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.maplibre.android.maps.MapView

/**
 * Renders the hardware-accelerated MapLibre MapView directly onto Android Auto's Surface
 * using a VirtualDisplay + Presentation for smooth ~30-60 FPS rendering with zero double-copy overhead.
 */
class CarMapSurfaceRenderer(
    private val carContext: CarContext,
    private val lifecycle: Lifecycle
) : SurfaceCallback, DefaultLifecycleObserver {

    private val app = carContext.applicationContext as GameNavApplication
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val sceneController = MapSceneController(carContext.applicationContext, app.themeRepository)

    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var mapView: MapView? = null
    private var surfaceWidth: Int = 0
    private var surfaceHeight: Int = 0
    private var stateJobs: MutableList<Job> = mutableListOf()

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
        app.startLocationTrackingIfPermitted()
    }

    override fun onStart(owner: LifecycleOwner) {
        mainHandler.post { runCatching { mapView?.onStart() } }
    }

    override fun onResume(owner: LifecycleOwner) {
        mainHandler.post { runCatching { mapView?.onResume() } }
    }

    override fun onPause(owner: LifecycleOwner) {
        mainHandler.post { runCatching { mapView?.onPause() } }
    }

    override fun onStop(owner: LifecycleOwner) {
        mainHandler.post { runCatching { mapView?.onStop() } }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(null)
        tearDownPresentation()
        scope.cancel()
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        val surface = surfaceContainer.surface ?: return
        val width = surfaceContainer.width.coerceAtLeast(1)
        val height = surfaceContainer.height.coerceAtLeast(1)
        val dpi = surfaceContainer.dpi.coerceAtLeast(160)

        mainHandler.post {
            tearDownPresentation()
            surfaceWidth = width
            surfaceHeight = height
            createPresentationOnSurface(surface, width, height, dpi)
        }
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        mainHandler.post {
            sceneController.setVisibleAreaRect(surfaceWidth, surfaceHeight, visibleArea)
        }
    }

    override fun onStableAreaChanged(stableArea: Rect) {
        mainHandler.post {
            sceneController.setVisibleAreaRect(surfaceWidth, surfaceHeight, stableArea)
        }
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        mainHandler.post {
            tearDownPresentation()
        }
    }

    override fun onScroll(distanceX: Float, distanceY: Float) {
        mainHandler.post {
            sceneController.scrollBy(distanceX, distanceY)
        }
    }

    override fun onFling(velocityX: Float, velocityY: Float) {
        mainHandler.post {
            sceneController.scrollBy(velocityX * 0.08f, velocityY * 0.08f)
        }
    }

    override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
        mainHandler.post {
            sceneController.scaleBy(scaleFactor)
        }
    }

    private fun createPresentationOnSurface(surface: Surface, width: Int, height: Int, dpi: Int) {
        val displayManager = carContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displayManager.createVirtualDisplay(
            "GameNavAutoMapDisplay",
            width,
            height,
            dpi,
            surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
        )
        virtualDisplay = display

        val mapPresentation = Presentation(carContext, display.display)
        val container = FrameLayout(mapPresentation.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val mv = MapView(mapPresentation.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            onCreate(null)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                onStart()
            }
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                onResume()
            }
        }
        container.addView(mv)
        mapPresentation.setContentView(container)
        mapPresentation.show()

        presentation = mapPresentation
        mapView = mv

        mv.getMapAsync { mapLibreMap ->
            sceneController.attachMap(
                mapLibreMap = mapLibreMap,
                initialTheme = app.themeRepository.activeTheme.value,
                initialState = app.navigationEngine.state.value
            )
            startObservers()
        }
    }

    private fun startObservers() {
        stopObservers()
        stateJobs += scope.launch {
            app.themeRepository.activeTheme.collect { theme ->
                sceneController.applyTheme(theme)
            }
        }
        stateJobs += scope.launch {
            app.themeRepository.activeAvatar.collect { avatar ->
                sceneController.applyAvatar(avatar)
            }
        }
        stateJobs += scope.launch {
            app.navigationEngine.state.collect { navState ->
                sceneController.renderState(navState)
            }
        }
    }

    private fun stopObservers() {
        stateJobs.forEach { it.cancel() }
        stateJobs.clear()
    }

    private fun tearDownPresentation() {
        stopObservers()
        sceneController.detachMap()
        mapView?.let { mv ->
            runCatching {
                mv.onPause()
                mv.onStop()
                mv.onDestroy()
            }
        }
        mapView = null
        runCatching { presentation?.dismiss() }
        presentation = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
    }
}

package com.neuronrobotics.bowlerstudio.threed;

import com.neuronrobotics.bowlerkernel.Bezier3d.Manipulation;
import com.neuronrobotics.bowlerstudio.BowlerKernel;
import com.neuronrobotics.bowlerstudio.BowlerStudio;

/*
 * Copyright (c) 2011, 2013 Oracle and/or its affiliates.
 * All rights reserved. Use is subject to license terms.
 *
 * This file is available and licensed under the following license:
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  - Redistributions of source code must retain the above copyright
 *    notice, this list of conditions and the following disclaimer.
 *  - Redistributions in binary form must reproduce the above copyright
 *    notice, this list of conditions and the following disclaimer in
 *    the documentation and/or other materials provided with the distribution.
 *  - Neither the name of Oracle nor the names of its
 *    contributors may be used to endorse or promote products derived
 *    from this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
 * LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

import com.neuronrobotics.bowlerstudio.BowlerStudioController;
import com.neuronrobotics.bowlerstudio.BowlerStudioModularFrame;
import com.neuronrobotics.bowlerstudio.ConnectionManager;
//import com.neuronrobotics.bowlerstudio.CreatureLab3dController;
import com.neuronrobotics.bowlerstudio.IssueReportingExceptionHandler;
//import com.neuronrobotics.bowlerstudio.assets.AssetFactory;
import com.neuronrobotics.bowlerstudio.creature.CadFileExporter;
import com.neuronrobotics.bowlerstudio.creature.EngineeringUnitsSliderWidget;
import com.neuronrobotics.bowlerstudio.creature.IMobileBaseUI;
import com.neuronrobotics.bowlerstudio.creature.IOnEngineeringUnitsChange;
import com.neuronrobotics.bowlerstudio.physics.TransformFactory;
import com.neuronrobotics.bowlerstudio.scripting.CaDoodleLoader;
import com.neuronrobotics.bowlerstudio.scripting.ScriptingEngine;
import com.neuronrobotics.bowlerstudio.scripting.cadoodle.CaDoodleFile;
import com.neuronrobotics.bowlerstudio.threed.VirtualCameraMobileBase.ProjectionMode;
import com.neuronrobotics.imageprovider.AbstractImageProvider;
import com.neuronrobotics.imageprovider.IVirtualCameraFactory;
import com.neuronrobotics.imageprovider.VirtualCameraFactory;
import com.neuronrobotics.nrconsole.util.FileSelectionFactory;
//import com.neuronrobotics.nrconsole.util.FileSelectionFactory;
import com.neuronrobotics.sdk.addons.kinematics.math.RotationNR;
import com.neuronrobotics.sdk.addons.kinematics.math.TransformNR;
import com.neuronrobotics.sdk.common.BowlerAbstractDevice;
import com.neuronrobotics.sdk.common.DMDevice;
import com.neuronrobotics.sdk.common.Log;
import eu.mihosoft.vrl.v3d.CSG;
import eu.mihosoft.vrl.v3d.Vector3d;
import eu.mihosoft.vrl.v3d.Vertex;
import eu.mihosoft.vrl.v3d.Cylinder;
import eu.mihosoft.vrl.v3d.MissingManipulatorException;
import eu.mihosoft.vrl.v3d.Polygon;
import eu.mihosoft.vrl.v3d.parametrics.CSGDatabase;
import eu.mihosoft.vrl.v3d.parametrics.CSGDatabaseInstance;
import eu.mihosoft.vrl.v3d.parametrics.IParameterChanged;
import eu.mihosoft.vrl.v3d.parametrics.LengthParameter;
import eu.mihosoft.vrl.v3d.parametrics.Parameter;
import javafx.collections.ObservableList;
//import javafx.embed.swing.JFXPanel;
//import javafx.embed.swing.SwingFXUtils;
import javafx.animation.PauseTransition;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.event.EventType;
import javafx.geometry.Point2D;
import javafx.geometry.Point3D;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.effect.BlendMode;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.DragEvent;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.*;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.DrawMode;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.TriangleMesh;
import javafx.stage.Stage;
import javafx.scene.transform.Affine;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Transform;
import javafx.scene.transform.NonInvertibleTransformException;
import javafx.geometry.Bounds;
import javafx.util.Duration;

// Development, for objectDistance methode
//import com.sun.javafx.geom.PickRay;
//import com.sun.javafx.geom.Vec3d;
//import com.sun.javafx.scene.NodeHelper;
//import com.sun.javafx.scene.input.PickResultChooser;

import javax.imageio.ImageIO;
import java.io.File;
import java.util.*;

/**
 * MoleculeSampleApp.
 */
public class BowlerStudio3dEngine implements ICameraChangeListener, IMobileBaseUI {

	private static final double pointLightIntensity = 0.5;
	private static final double ambientLightIntensity = 0.1;
	private static final double controlsLightIntensity = 1;
	private static final double OrthFOV = 1;
	/** Work plane noise in percentage [0-100%]. */
	private static final int WORKPLANE_NOISE_PERCENT = 25;
	/** Grid lines replacing a skipped (coarser) line are this many px wider. */
	private static final int SKIPPED_LINE_WIDTH_BONUS_PX = 2;
	/**
	 * Shared work-plane fill opacity for the plain background and the grid-texture
	 * quad, so the open surface looks identical in either mode.
	 */
	private static final double WORKPLANE_OPACITY = 0.45;
	/** Camera distance (mm) at which the hand renders at scale 1.0. */
	private static final double HAND_REFERENCE_DISTANCE = 300;
	private volatile boolean focusing = false;
	private volatile boolean abortFocus = false;
	private int NUMBER_OF_INTERPOLATION_STEPS = 30;

	private boolean orthographicMode = false;
	private static boolean movingActive = false;

	/**
	 *
	 */
	private static final long serialVersionUID = 6744581340628622682L;

	private static final TransformNR autoSpinSpeed = new TransformNR(0, 0, 0, new RotationNR(0, 0.25, 0));

	/** The root group. */
	private final Group rootGroup = new Group();

	/**
	 * Container the SubScene was added to, if any. Mouse handlers are installed on
	 * both it and the SubScene: an AnchorPane is picked over its whole bounds, so
	 * container handling survives cases where child picking does not reach the
	 * SubScene.
	 */
	private Node mouseHost;

	/**
	 * The filters installed by {@link #handleMouse(Node)}, so a re-install can
	 * remove the previous set instead of stacking a second copy that would apply
	 * every drag delta twice.
	 */
	private final MouseHandlerSet mouseHandlers = new MouseHandlerSet();

	/** The workplane group. */
	private GridHolder workplaneGroup;

	/** The custom workplane group. */
	private Group customWorkplaneGroupSolid = new Group();
	private Group customWorkplaneGroupTransparent = new Group();

	/** The axis group. */
	final Group axisGroup = new Group();

	/** The grid group. */
	final Group gridGroup = new Group();

	/** The XYZ-ruler group. */
	private final Group rulerGroup = new Group();
	private Affine rulerOffset = new Affine();
	private Affine rulerInWorkplaneOffset = new Affine();

	/** The world. */
	final Xform world = new Xform();

	/** The camera. */
	final PerspectiveCamera camera = new PerspectiveCamera(true);
	/** The camera distance. */
	// final double cameraDistance = 4000;

	/** The molecule group. */
	final Xform moleculeGroup = new Xform();

	/** The one frame. */
	double ONE_FRAME = 1.0 / 24.0;

	/** The delta multiplier. */
	double DELTA_MULTIPLIER = 200.0;

	/** The control multiplier. */
	double CONTROL_MULTIPLIER = 0.1;

	/** The shift multiplier. */
	double SHIFT_MULTIPLIER = 0.1;

	/** The alt multiplier. */
	double ALT_MULTIPLIER = 0.5;

	/** The mouse pos x. */
	double mousePosX;

	/** The mouse pos y. */
	double mousePosY;

	/** The mouse old x. */
	double mouseOldX;
	private boolean aboveSplit = false;

	/** The mouse old y. */
	double mouseOldY;

	/** The mouse delta x. */
	double mouseDeltaX;

	/** The mouse delta y. */
	double mouseDeltaY;
	// Mouse velocity controls orbit sensitivity; the camera itself has no inertia.
	private boolean adaptiveOrbitEnabled;
	private long orbitLastDragNs;
	private double orbitVelocityX;
	private double orbitVelocityY;
	private final double orbitMin = SceneStyleConfig.getDouble("camera.orbit.min", 0.012);
	private final double orbitMax = SceneStyleConfig.getDouble("camera.orbit.max", 0.080);
	private final double orbitHalf = SceneStyleConfig.getDouble("camera.orbit.half", 700.0);
	private final double orbitRiseMs = SceneStyleConfig.getDouble("camera.orbit.riseMs", 250);
	private final double orbitFallMs = SceneStyleConfig.getDouble("camera.orbit.fallMs", 120);

	/** The manipulator group. */
	private final Group manipulatorGroup = new Group();

	/** The look group. */
	private final Group lookGroup = new Group();

	/** The camera group. */
	private final Group cameraGroup = new Group();
	private final Group cameraTrackingGroup = new Group();

	/** The user group for the user defined objects and the navigation cube */
	private final Group userGroup = new Group();
	// Skip first userGroup nodes, which are not user objects
	private static int SKIP_USERGROUP_NODES = 0;

	/** The scene. */
	private SubScene scene;

	/** The ground group. */
	private Group groundGroup;

	private Group group;

	private boolean captureMouse = false;
	private Button export;

	private VirtualCameraMobileBase flyingCamera;
	private Group handGroup = new Group();
	private double upDown = 0;
	private double leftRight = 0;
	private HashMap<CSG, MeshView> csgMap = new HashMap<>();
	private HashMap<CSG, File> csgSourceFile = new HashMap<>();
	private HashMap<MeshView, Axis> axisMap = new HashMap<>();
	private String lastFileSelected = "";
	private int lastFileLine = 0;
	private File defaultStlDir;
	private TransformNR defaultCameraView = new TransformNR(0, 0, 0, new RotationNR(90 - 127, 24, 0));
	// private static final TransformNR offsetForVisualization = new
	// TransformNR(0, 0, 0, new RotationNR(0,0, 0));

	private Button back;
	private Button fwd;
	private Button home;
	private int debuggerIndex = 0;
	private ArrayList<String> debuggerList = new ArrayList<>();
	private CSG selectedCsg = null;

	private long lastMosueMovementTime = System.currentTimeMillis();

	// private List<CSG> selectedSet = null;
	private TransformNR previousTarget = new TransformNR();

	private long lastSelectedTime = System.currentTimeMillis();

	private long timeForAutospin = 5000;

	// Hides both grids while the camera moves, restoring them once it settles.
	private static final double GRID_HIDE_SETTLE_MS = 150;
	private PauseTransition gridHideTimer;

	// private CheckBox spin;
	// private CheckBox autoHighlight;

	private boolean rebuildingUIOnerror = false;
	// private static int sumVert = 0;
	private CheckMenuItem autoHighlight;
	private CheckMenuItem spin;
	private HBox controlsChecks;
	private Thread autospingThread = null;
	private CheckMenuItem showRuler;
	private TransformNR targetNR;
	private TransformNR poseToMove = new TransformNR();
	private ArrayList<ICameraChangeListener> listeners = new ArrayList<>();
	private Affine gridPlacementAffine = new Affine();
	private Group controlHandleGroup = new Group();
	private volatile boolean waitingForCompletion;

	private Pane overlayPane = null;
	private static PhongMaterial phongMaterialRuler = new PhongMaterial(Color.BLACK);
	private IControlsMap map = null;

	private double mouseScale = 2.0;
	private MeshView handMesh;
	private ImageView homeIcon;
	private ImageView generateIcon;
	private ImageView clearIcon;
	private boolean move = true;
	private boolean disabeControl = false;
	private String name;
	private double fieldOfViewDefualt;
	private static Color lightGrid = Color.web("#40206080");
	private static Color gridColor = Color.web("#4838A880");
	private static Color gridKey = Color.web("#0000Fa");
	private ArrayList<GridHolder> grids = new ArrayList<BowlerStudio3dEngine.GridHolder>();
	private AmbientLight ambientLight;
	private AmbientLight controlLight;

	public static class GridHolder {
		private double xSizeMM;
		private double ySizeMM;
		// public Group wp;
		private Group bigGridView = new Group();
		private Group smallGridView = new Group();
		private Group outlineView = new Group();
		private Group backgroundView = new Group();
		// Two representations of each grid, kept in memory and swapped by camera
		// motion: crisp 3D line geometry (used when the camera is still) and a
		// single textured quad (used while the camera is moving).
		private MeshView bigLinesView;
		// private MeshView bigTextureView;
		private MeshView smallLinesView;
		private MeshView backgroundNoLines;
		private MeshView backgroundWithGrid;
		// private MeshView smallTextureView;
		// private Affine mmOffset = new Affine();
		private Scale SNAP1x = new Scale(1, 1, 1);
		private Scale SNAP10x = new Scale(1, 1, 1);
		// Written from camera-callback threads, read on the FX thread; volatile so
		// the FX thread cannot act on a stale value.
		private volatile boolean visible = true;
		private volatile boolean showLines = true;
		private volatile boolean showSmallGrid = true;
		private volatile boolean cameraMoving = false;

		private double snapSize = 1;
		private int lastZoomDepth;

		public void hideLines() {
			showLines = false;
			applyVisibility();
		}

		public void showLines() {
			showLines = true;
			applyVisibility();
		}

		public void setSnap(double snapGridValue) {
			if (snapGridValue < 0.1)
				snapGridValue = 1; // disable grid scaling below .1mm
			SNAP1x.setX(snapGridValue);
			SNAP1x.setY(snapGridValue);
			SNAP1x.setZ(snapGridValue);
			SNAP10x.setX(snapGridValue);
			SNAP10x.setY(snapGridValue);
			SNAP10x.setZ(snapGridValue);
			snapSize = snapGridValue;
		}

		public void setVisible(boolean b) {
			visible = b;
			Log.debug("Setting workplane visable " + b);
			applyVisibility();
		}

		public void setSmallGridVis(boolean b) {
			if (b != showSmallGrid) {
				// Log.error(new Exception("Toggle small grid to " + b));
				showSmallGrid = b;
				applyVisibility();
			}
		}

		// Store both representations of the grids, then pick which one renders.
		public void setGridViews(MeshView bigLines, MeshView smallLines, MeshView noLines, MeshView gridTexture) {
			if (bigLines == null || smallLines == null || noLines == null || gridTexture == null)
				throw new RuntimeException("Elements must not be null");
			backgroundNoLines = noLines;
			backgroundWithGrid = gridTexture;
			bigLinesView = bigLines;
			smallLinesView = smallLines;
			applyVisibility();
		}

		// Single place that maps the stored intent (visible / grid shown / small-grid
		// zoom gate / camera motion) onto the actual nodes. Every state change funnels
		// through here so no caller can leave a portion of the workplane visible. The
		// background follows visible alone; outline and both grids additionally need
		// showLines, and each grid renders as line geometry when still or as a single
		// textured quad while the camera moves.
		private void applyVisibility() {
			String mm = SceneStyleConfig.getString("grid.motionMode", "texture").toLowerCase(Locale.ROOT);
			boolean isTextureMode = mm.equals("texture");
			boolean backgroundVis = isTextureMode && visible && showLines && cameraMoving;
			boolean unknownVar = !mm.equals("major") && !mm.equals("all") && !isTextureMode && !mm.equals("hidden");
			String motionMode = unknownVar ? "all" : mm;
			BowlerStudio.runLater(() -> {
				boolean grids = visible && showLines;
				boolean showSmall = grids && showSmallGrid;


				boolean movingTexture = cameraMoving && isTextureMode;
				boolean movingAllLines = cameraMoving && motionMode.equals("all");
				boolean movingMajorLines = cameraMoving && motionMode.equals("major");
				boolean still = !cameraMoving;

				if (bigLinesView != null)
					bigLinesView.setVisible(grids && (still || movingAllLines || movingMajorLines || backgroundVis));

				if (smallLinesView != null)
					smallLinesView.setVisible(showSmall && (still || movingAllLines));

				if (backgroundWithGrid != null) {
					if (isTextureMode && showSmallGrid) {
						// Ground fill is hidden only while the camera moves in texture mode,
						// where the textured grid quad (background + grid) stands in for it.
						// The zoom gate applies to the small grid, never to the ground, so a
						// zoomed-out moving camera still shows the ground.
						backgroundNoLines.setVisible((visible && showLines && !cameraMoving) || (!showLines));
						backgroundWithGrid.setVisible(backgroundVis);
					} else {
						backgroundNoLines.setVisible(true);
						backgroundWithGrid.setVisible(false);
					}
				}

				backgroundView.setVisible(visible);
				outlineView.setVisible(grids);
			});
		}

		public void setCameraMoving(boolean moving) {
			cameraMoving = moving;
			applyVisibility();
		}

		public boolean isVisible() {
			return visible;
		}

		public void setMouseTransparent(boolean b) {
			bigGridView.setMouseTransparent(true);
			smallGridView.setMouseTransparent(true);
			outlineView.setMouseTransparent(true);
			backgroundView.setMouseTransparent(b);
			// Both background surfaces are pick surfaces in turn (the still grid and
			// the moving grid); whichever one is not visible right now is swapped in
			// later. Covering only getIntersectionNode() leaves the other pickable,
			// and it then swallows presses meant for the selection plane.
			if (backgroundNoLines != null)
				backgroundNoLines.setMouseTransparent(b);
			if (backgroundWithGrid != null)
				backgroundWithGrid.setMouseTransparent(b);
		}

		public void addEventFilter(EventType<MouseEvent> mousePressed, final EventHandler<MouseEvent> object) {
			getIntersectionNode().addEventFilter(mousePressed, object);
		}

		public void transformsAdd(Affine wpPickPlacement) {
			// TODO Auto-generated method stub
			bigGridView.getTransforms().addAll(wpPickPlacement);
			smallGridView.getTransforms().addAll(wpPickPlacement);
			outlineView.getTransforms().addAll(wpPickPlacement);
			backgroundView.getTransforms().addAll(wpPickPlacement);
		}

		public void removeEventFilter(EventType<MouseEvent> any, EventHandler<MouseEvent> workplaneManager) {
			getIntersectionNode().removeEventFilter(any, workplaneManager);
		}

		public MeshView getIntersectionNode() {
			if (backgroundNoLines == null || backgroundWithGrid == null)
				return null;
			applyVisibility();
			if (backgroundNoLines.isVisible())
				return backgroundNoLines;
			return backgroundWithGrid;
		}

		// public void setIntersectionNode(MeshView intersectionNode) {
		// this.intersectionNode = intersectionNode;
		// }

		public int getLastZoomDepth() {
			return lastZoomDepth;
		}

		public void setLastZoomDepth(int lastZoomDepth) {
			this.lastZoomDepth = lastZoomDepth;
		}
	}

	public void setOverlayPane(Pane overlayP) {
		this.overlayPane = overlayP;
	}

	public Pane getOverlayPane() {
		return overlayPane;
	}

	public double cameraDistanceToPixelPerMM() {
		double fovRad = Math.toRadians(camera.getFieldOfView());
		// 500mm projection plane
		return getSubScene().getHeight() / (1000.0 * Math.tan(fovRad / 2.0));
	}

	// Converts a 3D world point to a 2D point in the scene/screen (default
	// workplane only)
	public Point2D worldToScene(Point3D world3D) {
		Point2D screenPt = controlHandleGroup.getChildren().get(1).localToScreen(world3D);
		return scene.screenToLocal(screenPt);
	}

	// Find the 3D world Z-point for a given 3D world X, Y point and the 2D
	// scene/screen point
	public double sceneToWorldFixedXY_WP(Point2D scenePixel, double fixedX, double fixedY) {
		Transform wp = gridPlacementAffine;

		VirtualCameraMobileBase cam = getVirtualcam();
		TransformNR c2w = cam.getCamerFrame().times(new TransformNR(0, 0, cam.getZoomDepth()));
		Vector3d origin = new Vector3d(c2w.getX(), c2w.getY(), c2w.getZ());

		double ppm = cameraDistanceToPixelPerMM();
		double cx = overlayPane.getWidth() / 2.0;
		double cy = overlayPane.getHeight() / 2.0;
		double camX = -(scenePixel.getX() - cx) / ppm;
		double camY = -(scenePixel.getY() - cy) / ppm;

		Vector3d target = new Vector3d(camX, camY, 500.0).transform(TransformFactory.nrToCSG(c2w));
		Vector3d dir = target.minus(origin);
		dir.normalize();

		try {
			Transform inv = wp.createInverse();
			Point3D localOrigin = inv.transform(new Point3D(origin.x, origin.y, origin.z));
			Point3D localDirPt = inv.deltaTransform(new Point3D(dir.x, dir.y, dir.z));
			Vector3d localDir = new Vector3d(localDirPt.getX(), localDirPt.getY(), localDirPt.getZ());

			double ox = localOrigin.getX();
			double oy = localOrigin.getY();
			double dx = localDir.x;
			double dy = localDir.y;

			// Minimize distance squared to line
			double denom = dx * dx + dy * dy;
			double t;
			if (denom < 1e-9)
				t = 0; // Parallel, use origin
			else
				t = ((fixedX - ox) * dx + (fixedY - oy) * dy) / denom;

			// Limit range to within -1200 and +1200mm
			return Math.max(-1200, Math.min(localOrigin.getZ() + t * localDir.z, 1200));

		} catch (NonInvertibleTransformException e) {
			return 0;
		}
	}

	// Find the 3D world X,Y-point for a given 3D world Z point and the 2D
	// scene/screen point
	public Point3D sceneToWorldFixedZ_WP(Point2D scenePixel, double fixedZ) {
		Transform wp = gridPlacementAffine;

		// Get camera ray in world space
		VirtualCameraMobileBase cam = getVirtualcam();
		TransformNR c2w = cam.getCamerFrame().times(new TransformNR(0, 0, cam.getZoomDepth()));
		Vector3d origin = new Vector3d(c2w.getX(), c2w.getY(), c2w.getZ());

		double ppm = cameraDistanceToPixelPerMM();
		double cx = overlayPane.getWidth() / 2.0;
		double cy = overlayPane.getHeight() / 2.0;
		double camX = -(scenePixel.getX() - cx) / ppm;
		double camY = -(scenePixel.getY() - cy) / ppm;

		Vector3d target = new Vector3d(camX, camY, 500.0).transform(TransformFactory.nrToCSG(c2w));
		Vector3d dir = target.minus(origin);
		dir.normalize();

		try {
			Transform inv = wp.createInverse();
			Point3D localOrigin = inv.transform(new Point3D(origin.x, origin.y, origin.z));
			Point3D localDirPt = inv.deltaTransform(new Point3D(dir.x, dir.y, dir.z));
			Vector3d localDir = new Vector3d(localDirPt.getX(), localDirPt.getY(), localDirPt.getZ());

			double localZDir = localDir.z;
			if (Math.abs(localZDir) < 1e-9)
				// Ray is parallel to the Z plane, use origin's XY at fixedZ
				return new Point3D(localOrigin.getX(), localOrigin.getY(), fixedZ);

			double t = (fixedZ - localOrigin.getZ()) / localZDir;

			double localX = localOrigin.getX() + t * localDir.x;
			double localY = localOrigin.getY() + t * localDir.y;

			return new Point3D(localX, localY, fixedZ);

		} catch (NonInvertibleTransformException e) {
			return new Point3D(0, 0, fixedZ);
		}
	}

	// Gives the scale factor for a 1MM object to produce 1 pixel on screen
	public double screenToSceneMMscale(Point3D scenePosition) {

		VirtualCameraMobileBase vcam = getVirtualcam();
		TransformNR c2w = vcam.getCamerFrame().times(new TransformNR(0, 0, vcam.getZoomDepth()));

		// Camera to object vector
		double dx = scenePosition.getX() - c2w.getX();
		double dy = scenePosition.getY() - c2w.getY();
		double dz = scenePosition.getZ() - c2w.getZ();

		// Camera rotation matrix
		double fwdX = c2w.getRotation().getRotationMatrix()[0][2];
		double fwdY = c2w.getRotation().getRotationMatrix()[1][2];
		double fwdZ = c2w.getRotation().getRotationMatrix()[2][2];
		// Project position vector onto camera forward axis, 0.1mm minimum distance
		double minDistance = Math.max(0.1, dx * fwdX + dy * fwdY + dz * fwdZ);

		return (2.0 * minDistance * Math.tan(Math.toRadians(camera.getFieldOfView()) / 2.0))
				/ getSubScene().getHeight();

	}

	public BowlerStudio3dEngine addListener(ICameraChangeListener listener) {
		if (!listeners.contains(listener))
			listeners.add(listener);
		return this;
	}

	public BowlerStudio3dEngine removeListener(ICameraChangeListener listener) {
		if (listeners.contains(listener))
			listeners.remove(listener);
		return this;
	}

	/**
	 * Instantiates a new jfx3d manager.
	 *
	 * @param string
	 */
	public BowlerStudio3dEngine(String name) {
		this.name = name;
		BowlerStudio.runLater(() -> {
			Thread.currentThread().setUncaughtExceptionHandler(new IssueReportingExceptionHandler());
		});
		com.neuronrobotics.sdk.common.Log.debug("Setting Scene " + name);
		setSubScene(new SubScene(getRoot(), 10, 10, true, SceneAntialiasing.BALANCED));

		// Show JavaFX diagnostics info
		ModuleLayer.boot().modules().stream().filter(m -> m.getName().startsWith("javafx"))
				.forEach(m -> com.neuronrobotics.sdk.common.Log.info(m.getName() + ": " + m.getDescriptor().version()));
		fieldOfViewDefualt = camera.getFieldOfView();
	}

	public void addObject(Object o, File source) {
		addObject(o, source, null);
	}

	public void addObject(Object o, File source, ArrayList<CSG> cache) {
		try {
			if (List.class.isInstance(o)) {
				List<Object> c = (List<Object>) o;
				for (int i = 0; i < c.size(); i++) {
					// Log.warning("Loading array Lists with removals " + c.get(i));
					addObject(c.get(i), source, cache);
				}
				return;
			}
			if (CaDoodleFile.class.isInstance(o)) {
				addObject(CaDoodleLoader.filterForDisplay((CaDoodleFile) o, true), source, cache);
				return;
			}
			javafx.scene.paint.Color color = new javafx.scene.paint.Color(Math.random() * 0.5 + 0.5,
					Math.random() * 0.5 + 0.5, Math.random() * 0.5 + 0.5, 1);
			double stroke = 0.5;
			if (CSG.class.isInstance(o)) {
				CSG csg = (CSG) o;
				if (cache == null) {
					BowlerStudio.runLater(() -> {
						// new RuntimeException().printStackTrace();
						addObject(csg, source, csg.getColor().getOpacity(), CSGDatabase.getInstance());
					});
				} else {
					cache.add(csg);
				}

				return;

			} else if (Tab.class.isInstance(o)) {

				BowlerStudioController.getBowlerStudio().addTab((Tab) o, true);

				return;

			} else if (Node.class.isInstance(o)) {

				addUserNode((Node) o);
				return;

			} else if (Polygon.class.isInstance(o)) {
				Polygon poly = (Polygon) o;
				List<Vertex> vertices = poly.getVertices();

				BowlerStudio.runLater(() -> {
					// for (int i = 0; i < vertices.size(); i++) {
					// CSG csg= new Cylinder(0,stroke/2,stroke,3).toCSG()
					// .move(vertices.get(i))
					// .setColor(new javafx.scene.paint.Color(Math.random() * 0.5 + 0.5,
					// Math.random() * 0.5 + 0.5, Math.random() * 0.5 + 0.5, 1));
					// csg.setIsWireFrame(true);
					// getBowlerStudio().addNode(csg.getMesh());
					// }

					MeshView current = BowlerStudioController.createPolygonOutlineMesh(vertices);
					PhongMaterial material = new PhongMaterial(poly.getColor());
					// Set diffuse color to black and use self-illumination
					material.setDiffuseColor(poly.getColor());
					material.setSelfIlluminationMap(null); // Reset any existing map

					// Use specular color for the line color (works without lighting)
					material.setSpecularColor(poly.getColor());
					material.setSpecularPower(1.0);
					current.setMaterial(material);
					current.setCullFace(CullFace.NONE);
					addUserNode(current);

				});
				setSelectedCsg(poly.getVertices().get(0).pos);
				return;
			} else if (Vertex.class.isInstance(o)) {
				Vertex v = (Vertex) o;
				CSG csg = new Cylinder(0, stroke / 2, stroke, 3).toCSG().move(v).setColor(new javafx.scene.paint.Color(
						Math.random() * 0.5 + 0.5, Math.random() * 0.5 + 0.5, Math.random() * 0.5 + 0.5, 0.25));
				addUserNode(csg.getMesh());
				return;
			} else if (Vector3d.class.isInstance(o)) {
				Vector3d v = (Vector3d) o;
				setSelectedCsg(v);
				return;
			} else if (TransformNR.class.isInstance(o)) {
				TransformNR v = (TransformNR) o;
				setSelectedCsg(v);
				return;
			} else if (BowlerAbstractDevice.class.isInstance(o)) {
				BowlerAbstractDevice bad = (BowlerAbstractDevice) o;
				ConnectionManager.addConnection((BowlerAbstractDevice) o, bad.getScriptingName());
				return;
			} else if (DMDevice.wrappable(o)) {
				BowlerAbstractDevice bad;
				try {
					bad = new DMDevice(o);
					ConnectionManager.addConnection(bad, bad.getScriptingName());
				} catch (Exception e) {
					// Auto-generated catch block
					e.printStackTrace();
				}

			}
		} catch (Throwable t) {
			Log.error(t);
		}
	}

	public void setSelectedCsg(Vector3d v) {
		TransformNR poseToMove = new TransformNR(v.x, v.y, v.z, new RotationNR());
		setSelectedCsg(poseToMove);
	}

	public void setSelectedCsg(TransformNR poseToMove) {
		Affine manipulator2 = new Affine();
		focusToAffine(poseToMove, manipulator2);
	}

	public void rebuild(boolean b) {

		rebuild(b, null);
	}

	public void rebuild(boolean b, CSG hand) {
		if (hand == null)
			hand = new Cylinder(0, 2.5, 10, 20) // Top radius, bottom radius, height, nr. segments
					.toCSG().roty(90).setColor(Color.BLACK);
		rebuildingUIOnerror = true;

		com.neuronrobotics.sdk.common.Log.info("Rebuilding scene " + name);
		buildScene();

		com.neuronrobotics.sdk.common.Log.info("Rebuilding camera " + name);
		buildCamera(b, hand);

		com.neuronrobotics.sdk.common.Log.info("Rebuilding axis " + name);
		buildAxes(b);

		// Stop[] stops = null;
		// com.neuronrobotics.sdk.common.Log.info("Rebuilding gradient " + name);
		// getSubScene().setFill(new LinearGradient(125, 0, 225, 0, false,
		// CycleMethod.NO_CYCLE, stops));

		group = new Group(getSubScene());
		Scene s = new Scene(group);
		// handleKeyboard(s);
		reattachMouseHandlers();

		BowlerStudio.runLater(() -> {
			getFlyingCamera().setGlobalToFiducialTransform(defaultCameraView);
			// setScene(s);
			rebuildingUIOnerror = false;
			getControlsBox(homeIcon, generateIcon, clearIcon);
		});
	}

	/**
	 * Installs the camera controls on the SubScene and, when the SubScene has been
	 * placed in a container, on that container too. Call this after UI stack
	 * changes to ensure mouse events are properly routed to the controls map.
	 *
	 * <p>
	 * The controls also live on the container because events do not reliably reach
	 * the SubScene when the pointer is over empty space; the container is picked
	 * over its whole bounds, so the press that starts an orbit or carries a scroll
	 * is still seen. Installing is destructive: any previous filter set is removed
	 * first, so repeated calls (every {@code rebuild}) cannot stack duplicates.
	 */
	public void reattachMouseHandlers() {
		disabeControl = false;
		if (getSubScene() == null) {
			Log.error(new Exception("Failed to set up mouse"));
			return;
		}
		handleMouse(getSubScene());
		getSubScene().setMouseTransparent(false);
		if (mouseHost != null) {
			handleMouse(mouseHost);
			mouseHost.setMouseTransparent(false);
		}
	}

	private void highlightDebugIndex(int index, java.awt.Color c) {
		String trace = debuggerList.get(index);
		BowlerStudioController.getBowlerStudio().setHighlight(locateFile(getFilenameFromTrace(trace), getSelectedCsg()),
				getLineNumbereFromTrace(trace), c);
	}

	private String getFilenameFromTrace(String trace) {
		String[] parts = trace.split(":");
		return parts[0];
	}

	private int getLineNumbereFromTrace(String trace) {
		String[] parts = trace.split(":");
		return Integer.parseInt(parts[1]);
	}

	public void setControls(CheckMenuItem showRuler, CheckMenuItem idlespin, CheckMenuItem autohighlight) {
		this.showRuler = showRuler;
		rebuild(true);
		this.spin = idlespin;
		this.autoHighlight = autohighlight;
		idlespin.setOnAction((event) -> {
			resetMouseTime();
			if (spin.isSelected()) {
				autospingThread = new Thread(() -> {
					while (spin.isSelected()) {
						BowlerStudio.runLater(new Runnable() {
							@Override
							public void run() {
								autoSpin();
							}
						});
						try {
							Thread.sleep(30);
						} catch (InterruptedException e) {
							// Auto-generated catch block
							com.neuronrobotics.sdk.common.Log.error(e);
						}
					}
					com.neuronrobotics.sdk.common.Log.debug("Autospin Thread clean exit " + name);
				});
				autospingThread.setName("UI Autospin Thread " + name);
				autospingThread.start();
			}
		});

		showRuler.setOnAction((event) -> {
			boolean selected = showRuler.isSelected();
			// com.neuronrobotics.sdk.common.Log.error("CheckBox Action (selected: " +
			// selected +
			// ")");
			if (selected)
				showAxis();
			else
				hideAxis();
		});
		setControlsMap(new IControlsMap() {

			@Override
			public boolean timeToCancel(MouseEvent event) {
				return false;
			}

			@Override
			public boolean isZoom(ScrollEvent t) {
				return (ScrollEvent.SCROLL == t.getEventType());
			}

			@Override
			public boolean isSlowMove(MouseEvent event) {
				return false;
			}

			@Override
			public boolean isRotate(MouseEvent me) {
				boolean shiftDown = me.isShiftDown();
				boolean primaryButtonDown = me.isPrimaryButtonDown();
				boolean secondaryButtonDown = me.isSecondaryButtonDown();
				boolean ctrl = me.isControlDown();
				if (ctrl && primaryButtonDown && (!shiftDown))
					return true;
				if ((!shiftDown) && secondaryButtonDown)
					return true;
				return false;
			}

			@Override
			public boolean isMove(MouseEvent me) {
				boolean shiftDown = me.isShiftDown();
				boolean primaryButtonDown = me.isPrimaryButtonDown();
				boolean secondaryButtonDown = me.isSecondaryButtonDown();
				boolean middle = me.isMiddleButtonDown();
				boolean ctrl = me.isControlDown();
				if (middle)
					return true;
				if ((shiftDown) && secondaryButtonDown)
					return true;
				if (ctrl && shiftDown && primaryButtonDown)
					return true;

				return false;
			}
		});
	}

	public Group getControlsBox(ImageView homeIcon, ImageView generateIcon, ImageView clearIcon) {

		this.homeIcon = homeIcon;
		this.generateIcon = generateIcon;
		this.clearIcon = clearIcon;
		HBox controls = new HBox(10);
		home = new Button("Home");
		home.setTooltip(new javafx.scene.control.Tooltip("Home the camera"));

		if (homeIcon != null)
			home.setGraphic(homeIcon);

		home.setOnAction(event -> {
			focusOrientation(new TransformNR(0, 0, 0, new RotationNR(0, 45, -45)), new TransformNR(),
					getFlyingCamera().getDefaultZoomDepth());
		});

		export = new Button("Export");

		if (generateIcon != null)
			export.setGraphic(generateIcon);

		export.setOnAction(event -> {
			if (!getCsgMap().isEmpty()) {
				exportAll(false);

				BowlerStudio.runLater(() -> {
					export.setDisable(true);
				});
			} else
				com.neuronrobotics.sdk.common.Log.debug("Nothing to export!");

		});

		final Tooltip tooltip = new Tooltip();
		tooltip.setText("\nExport all of the parts on the screen\n" + "to manufacturing. STL and SVG\n");
		export.setTooltip(tooltip);
		Button clear = new Button("Clear");
		if (clearIcon != null)
			clear.setGraphic(clearIcon);

		clear.setOnAction(event -> {
			clearUserNode();
			removeObjects();
		});

		javafx.scene.layout.VBox allControls = new javafx.scene.layout.VBox();
		controlsChecks = new HBox(10);

		BowlerStudio.runLater(() -> controls.getChildren().addAll(home, export, clear));

		BowlerStudio.runLater(() -> allControls.getChildren().addAll(controlsChecks, controls));

		return new Group(allControls);
	}

	private void exportAll(boolean makePrintBed) {
		new Thread() {
			public void run() {
				setName("Exporting the CAD objects");
				ArrayList<CSG> csgs = new ArrayList<CSG>(getCsgMap().keySet());
				// if (makePrintBed) {
				// }

				com.neuronrobotics.sdk.common.Log.debug("Exporting " + csgs.size() + " parts");
				File baseDirForFiles = FileSelectionFactory.GetDirectory(getDefaultStlDir());
				try {
					ArrayList<File> files = new CadFileExporter(BowlerStudioController.getMobileBaseUI())
							.generateManufacturingParts(csgs, baseDirForFiles);
					for (File f : files) {
						com.neuronrobotics.sdk.common.Log.debug("Exported " + f.getAbsolutePath());

					}
					com.neuronrobotics.sdk.common.Log.debug("Success! " + files.size() + " parts exported");

				} catch (Exception e) {
					// Auto-generated catch block
					BowlerStudio.printStackTrace(e);
				}

				BowlerStudio.runLater(() -> {
					export.setDisable(false);
				});
			}
		}.start();
	}

	public boolean isAutoHightlight() {
		if (autoHighlight != null)
			return autoHighlight.isSelected();
		return false;
	}

	public Group getDebuggerBox() {
		HBox controls = new HBox(10);

		back = new Button("Back");
		fwd = new Button("Forward");

		fwd.setOnAction(event -> {
			BowlerStudioController.getBowlerStudio().clearHighlits();
			highlightDebugIndex(debuggerIndex, java.awt.Color.PINK);
			debuggerIndex--;
			if (debuggerIndex == 0) {
				fwd.disableProperty().set(true);
			}
			back.disableProperty().set(false);
			highlightDebugIndex(debuggerIndex, java.awt.Color.GREEN);
		});

		back.setOnAction(event -> {
			BowlerStudioController.getBowlerStudio().clearHighlits();
			highlightDebugIndex(debuggerIndex, java.awt.Color.PINK);
			debuggerIndex++;
			if (debuggerIndex >= debuggerList.size()) {
				back.disableProperty().set(true);
				debuggerIndex--;
			}
			if (debuggerIndex > 0)
				fwd.disableProperty().set(false);
			highlightDebugIndex(debuggerIndex, java.awt.Color.GREEN);
		});

		fwd.disableProperty().set(true);
		back.disableProperty().set(true);

		BowlerStudio.runLater(() -> controls.getChildren().addAll(new Label("Cad Debugger"), back, fwd));
		return new Group(controls);
	}

	/**
	 * Removes the objects.
	 */
	public void removeObjects() {
		// for (CSG previousCsg:getCsgMap().keySet())
		// for (Polygon poly:previousCsg.getPolygons())
		// sumVert-=(poly.vertices.size());
		// com.neuronrobotics.sdk.common.Log.error("Total Verts = "+sumVert);

		lookGroup.getChildren().clear();
		getCsgMap().clear();
		csgSourceFile.clear();
		axisMap.clear();
	}

	/**
	 * Removes the object.
	 *
	 * @param previousCsg the previous
	 */
	public void removeObject(CSG previousCsg) {
		// for (Polygon poly:previousCsg.getPolygons())
		// sumVert-=(poly.vertices.size());
		// com.neuronrobotics.sdk.common.Log.error("Total Verts = "+sumVert);

		// com.neuronrobotics.sdk.common.Log.error(" Removing a CSG from file:
		// "+previousCsg+" from
		// file "+csgSourceFile.get(previousCsg));
		MeshView previous = getCsgMap().get(previousCsg);
		if (previous != null) {
			lookGroup.getChildren().remove(previous);
			lookGroup.getChildren().remove(axisMap.get(previous));
			axisMap.remove(previous);
		}
		getCsgMap().remove(previousCsg);
		csgSourceFile.remove(previousCsg);
	}

	private void fireRegenerate(String key, File source, Set<CSG> currentObjectsToCheck) {
		new Thread() {
			public void run() {
				ArrayList<CSG> toAdd = new ArrayList<>();
				ArrayList<CSG> toRemove = new ArrayList<>();

				Object[] array = null;
				// synchronized (currentObjectsToCheck) {
				array = (Object[]) currentObjectsToCheck.toArray();
				// }
				for (int i = 0; i < currentObjectsToCheck.size(); i++) {
					com.neuronrobotics.sdk.common.Log
							.debug("Testing for Regenerating " + i + " of " + currentObjectsToCheck.size());
					try {
						CSG tester = (CSG) array[i];
						for (String p : tester.getParameters(CSGDatabase.getInstance())) {
							if (p.contentEquals(key) && !toRemove.contains(tester)) {
								com.neuronrobotics.sdk.common.Log.debug("Regenerating " + i + " on key " + p);
								try {
									CSG ret = tester.regenerate();
									toRemove.add(tester);
									toAdd.add(ret);
								} catch (Exception ex) {
									ex.printStackTrace(System.out);
								}
							}
						}
					} catch (Exception ex) {
						ex.printStackTrace(System.out);
					}
				}

				BowlerStudio.runLater(() -> {
					for (CSG add : toRemove)
						removeObject(add);
					BowlerStudio.runLater(() -> {
						for (CSG ret : toAdd)
							addObject(ret, source);
					});
				});

				com.neuronrobotics.sdk.common.Log.debug("Saving CSG database");
				try {
					CSGDatabase.getInstance().saveDatabase();
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}.start();
	}

	/**
	 * Adds the object.
	 *
	 * @param currentCsg the current
	 * @return the mesh view
	 */
	@Deprecated
	public MeshView addObject(CSG currentCsg, File source) {
		return addObject(currentCsg, source, currentCsg.getColor().getOpacity(), CSGDatabase.getInstance());
	}

	public MeshView addObject(CSG currentCsg, File source, double opacity, CSGDatabaseInstance instance) {
		if (currentCsg == null)
			return new MeshView();
		// for (Polygon poly:currentCsg.getPolygons())
		// sumVert+=(poly.vertices.size());
		// com.neuronrobotics.sdk.common.Log.error("Total Verts = "+sumVert);
		BowlerStudioModularFrame bowlerStudioModularFrame = BowlerStudioModularFrame.getBowlerStudioModularFrame();
		if (bowlerStudioModularFrame != null)
			bowlerStudioModularFrame.showCreatureLab();
		// com.neuronrobotics.sdk.common.Log.error(" Adding a CSG from file:
		// "+source.getName());
		if (getCsgMap().get(currentCsg) != null)
			return getCsgMap().get(currentCsg);

		MeshView mesh = currentCsg.getMesh();
		getCsgMap().put(currentCsg, mesh);
		BowlerStudio.runLater(() -> controlsChecks.getChildren().clear());
		Slider slider = AssemblySlider.getSlider(getCsgMap().keySet());
		BowlerStudio.runLater(() -> {
			controlsChecks.getChildren().addAll(slider);
		});
		csgSourceFile.put(currentCsg, source);
		Optional<Object> m = currentCsg.getStorage().getValue("manipulator");
		HashMap<javafx.event.EventType<MouseEvent>, EventHandler<MouseEvent>> eventForManipulation = null;
		try {
			if (HashMap.class.isInstance(m.get())) {
				eventForManipulation = (HashMap<javafx.event.EventType<MouseEvent>, EventHandler<MouseEvent>>) m.get();
			}
		} catch (java.util.NoSuchElementException ex) {
			eventForManipulation = null;
		}

		MeshView current = getCsgMap().get(currentCsg);
		if (opacity > 0) {
			PhongMaterial phongMaterial = (PhongMaterial) current.getMaterial();
			Color diffuseColor = phongMaterial.getDiffuseColor();
			diffuseColor = Color.color(diffuseColor.getRed(), diffuseColor.getGreen(), diffuseColor.getBlue(), opacity);
			phongMaterial.setDiffuseColor(diffuseColor);
		}
		current.setViewOrder(0);
		current.setCullFace(CullFace.BACK);// backs are tranparent
		// current.setCullFace(CullFace.NONE);// backs are black
		// ((PhongMaterial)
		// current.getMaterial()).setSpecularColor(javafx.scene.paint.Color.WHITE);
		// ((PhongMaterial)
		// current.getMaterial()).setDiffuseColor(javafx.scene.paint.Color.GRAY);

		ContextMenu cm = new ContextMenu();
		Menu infomenu = new Menu("Info...");
		infomenu.getItems().add(new MenuItem("Name = " + currentCsg.getName()));
		infomenu.getItems().add(new MenuItem("Mass = " + (currentCsg.getMassKG(0.001) * 1000) + " grams "));
		infomenu.getItems().add(new MenuItem("Total X = " + currentCsg.getTotalX()));
		infomenu.getItems().add(new MenuItem("Total Y = " + currentCsg.getTotalY()));
		infomenu.getItems().add(new MenuItem("Total Z = " + currentCsg.getTotalZ()));

		infomenu.getItems().add(new MenuItem("Maximums: "));
		infomenu.getItems().add(new MenuItem("Max X = " + currentCsg.getMaxX()));
		infomenu.getItems().add(new MenuItem("Max Y = " + currentCsg.getMaxY()));
		infomenu.getItems().add(new MenuItem("Max Z = " + currentCsg.getMaxZ()));

		infomenu.getItems().add(new MenuItem("Minimums: "));
		infomenu.getItems().add(new MenuItem("Min X = " + currentCsg.getMinX()));
		infomenu.getItems().add(new MenuItem("Min Y = " + currentCsg.getMinY()));
		infomenu.getItems().add(new MenuItem("Min Z = " + currentCsg.getMinZ()));

		cm.getItems().add(infomenu);

		Set<String> params = currentCsg.getParameters(instance);

		if (params != null) {
			Menu parameters = new Menu("Parameters...");
			parameters.setMnemonicParsing(false);
			for (String key : params) {
				Parameter param = instance.get(key);
				currentCsg.setParameterIfNull(instance, key);
				if (LengthParameter.class.isInstance(param)) {

					LengthParameter lp = (LengthParameter) param;

					String string = null;
					String string2 = null;
					if (lp.getOptions().size() > 1)
						try {
							string = lp.getOptions().get(1).toString();
							string2 = lp.getOptions().get(0).toString();
						} catch (Exception ex) {
							// some parameters from cadoodle do not work here...
							com.neuronrobotics.sdk.common.Log.error(ex);;
						}
					else {
						string = lp.getMM() + "";
						string2 = lp.getMM() + "";
					}
					try {
						EngineeringUnitsSliderWidget widget = new EngineeringUnitsSliderWidget(
								new IOnEngineeringUnitsChange() {

									@Override
									public void onSliderMoving(EngineeringUnitsSliderWidget s, double newAngleDegrees) {
										try {
											currentCsg.setParameterNewValue(instance, key, newAngleDegrees);

										} catch (Exception ex) {
											BowlerStudioController.highlightException(source, ex);
										}

									}

									@Override
									public void onSliderDoneMoving(EngineeringUnitsSliderWidget s,
											double newAngleDegrees) {
										// Get the set of objects to check for
										// regeneration after the initial
										// regeneration cycle.
										Set<CSG> objects = getCsgMap().keySet();
										cm.hide();// hide this menu because the new
													// CSG talks to the new menu

										fireRegenerate(key, source, objects);
										resetMouseTime();

									}
								}, Double.parseDouble(string), Double.parseDouble(string2), lp.getMM(), 400, key);
						CustomMenuItem customMenuItem = new CustomMenuItem(widget);
						customMenuItem.setHideOnClick(false);
						parameters.getItems().add(customMenuItem);
					} catch (Exception ex) {
						com.neuronrobotics.sdk.common.Log.error(ex);;
					}
					// com.neuronrobotics.sdk.common.Log.error("Adding Length Paramater " +
					// lp.getName());
				} else {
					try {
						Parameter lp = (Parameter) param;
						if (lp != null) {
							Menu paramTypes = new Menu(lp.getName() + " " + lp.getStrValue());
							paramTypes.setMnemonicParsing(false);
							for (String opt : lp.getOptions()) {
								String myVal = opt;
								MenuItem customMenuItem = new MenuItem(myVal);
								customMenuItem.setMnemonicParsing(false);
								customMenuItem.setOnAction(event -> {
									resetMouseTime();
									com.neuronrobotics.sdk.common.Log
											.debug("Updating " + lp.getName() + " to " + myVal);
									lp.setStrValue(myVal);
									instance.get(lp.getName()).setStrValue(myVal);
									for (IParameterChanged l : instance.getParamListeners(lp.getName())) {
										l.parameterChanged(lp.getName(), lp);
									}

									// Get the set of objects to check for
									// regeneration after the initioal
									// regeneration cycle.
									Set<CSG> objects = getCsgMap().keySet();
									cm.hide();// hide this menu because the new
												// CSG talks to the new menu
									fireRegenerate(key, source, objects);
								});
								paramTypes.getItems().add(customMenuItem);
							}

							parameters.getItems().add(paramTypes);
							// com.neuronrobotics.sdk.common.Log.error("Adding String Paramater " +
							// lp.getName());
						}
					} catch (Exception ex) {
						com.neuronrobotics.sdk.common.Log.error(ex);;
					}
				}
			}
			cm.getItems().add(parameters);
		}

		MenuItem exportObj = new MenuItem("Export OBJ...");
		exportObj.setOnAction(new EventHandler<ActionEvent>() {

			@Override
			public void handle(ActionEvent event) {
				currentCsg.addExportFormat("obj");
				exportManufacturingPart(currentCsg, source);
			}

		});

		MenuItem exportDXF = new MenuItem("Export SVG...");
		exportDXF.setOnAction(new EventHandler<ActionEvent>() {

			@Override
			public void handle(ActionEvent event) {
				currentCsg.addExportFormat("svg");
				exportManufacturingPart(currentCsg, source);
			}

		});
		cm.getItems().add(exportDXF);
		MenuItem blend = new MenuItem("Export Blender File...");
		blend.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent event) {
				currentCsg.addExportFormat("blend");
				exportManufacturingPart(currentCsg, source);
			}
		});
		cm.getItems().add(blend);

		MenuItem export = new MenuItem("Export STL...");
		export.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent event) {
				currentCsg.addExportFormat("stl");
				exportManufacturingPart(currentCsg, source);
			}
		});
		cm.getItems().add(export);
		cm.getItems().add(exportObj);

		MenuItem toWireframe = new MenuItem("To Wire Frame");
		toWireframe.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent event) {
				resetMouseTime();
				if (current.getDrawMode() == DrawMode.FILL) {
					toWireframe.setText("To Solid Fill");
					current.setDrawMode(DrawMode.LINE);
				} else {
					current.setDrawMode(DrawMode.FILL);
					toWireframe.setText("To Wire Frame");
				}
			}
		});
		cm.getItems().add(toWireframe);

		MenuItem hide = new MenuItem("Hide Object");
		hide.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent event) {
				resetMouseTime();
				removeObject(currentCsg);
			}
		});

		cm.getItems().add(hide);

		MenuItem cut = new MenuItem("Read Source");
		cut.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent event) {
				resetMouseTime();
				setSelectedCsg(currentCsg);
				new Thread() {
					public void run() {
						selectObjectsSourceFile(selectedCsg);
					}
				}.start();
			}
		});
		cm.getItems().add(cut);
		cm.addEventFilter(MouseEvent.MOUSE_RELEASED, new EventHandler<MouseEvent>() {
			@Override
			public void handle(MouseEvent event) {
				if (event.getButton() == MouseButton.SECONDARY) {
					com.neuronrobotics.sdk.common.Log.error("consuming right release button in cm filter");
					event.consume();
				}
			}
		});

		class closeTheMenuHandler implements EventHandler<MouseEvent> {
			long lastClickedTime = 0;

			@Override
			public void handle(MouseEvent event) {
				if (event.isSecondaryButtonDown())
					cm.show(current, event.getScreenX() - 10, event.getScreenY() - 10);
				else if (event.isPrimaryButtonDown()) {
					if (System.currentTimeMillis() - lastClickedTime < 500) {
						BowlerStudio.runLater(java.time.Duration.ofMillis(200), new Runnable() {
							@Override
							public void run() {
								setSelectedCsg(currentCsg);
							}
						});

					}
					lastClickedTime = System.currentTimeMillis();
				}
			}
		}
		closeTheMenuHandler cmh = new closeTheMenuHandler();
		if (!currentCsg.isWireFrame()) {
			BowlerStudio.runLater(() -> current.addEventHandler(MouseEvent.MOUSE_PRESSED, cmh));
			if (eventForManipulation != null) {
				HashMap<javafx.event.EventType<MouseEvent>, EventHandler<MouseEvent>> manip = eventForManipulation;
				for (javafx.event.EventType<MouseEvent> e : manip.keySet())
					BowlerStudio.runLater(() -> current.addEventHandler(e, manip.get(e)));
			}
		} else {
			current.setDrawMode(DrawMode.LINE);
			current.setPickOnBounds(false);
			current.setMouseTransparent(true);
		}
		// cm.getScene().addEventHandler(MouseEvent.MOUSE_EXITED, cmh);
		if (current == null)
			return new MeshView();

		if (!lookGroup.getChildren().contains(current)) {

			BowlerStudio.runLater(() -> {
				try {
					lookGroup.getChildren().add(current);
				} catch (Throwable e) {
					// duplicate
				}
			});

			if (showRuler != null) {
				Axis axes = new Axis(showRuler.isSelected());
				if (currentCsg.hasManipulator())

					BowlerStudio.runLater(() -> {
						try {
							axes.getTransforms().add(currentCsg.getManipulator());
						} catch (MissingManipulatorException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					});

				axisMap.put(current, axes);
				BowlerStudio.runLater(() -> lookGroup.getChildren().add(axes));
			}
		}

		// Log.warning("Adding new axes");
		return current;
	}

	public void exportManufacturingPart(CSG currentCsg, File source) {
		resetMouseTime();

		new Thread() {

			public void run() {
				try {

					setDefaultStlDir(new CadFileExporter(BowlerStudioController.getMobileBaseUI())
							.generateManufacturingParts(Arrays.asList(currentCsg),
									FileSelectionFactory.GetDirectory(getDefaultStlDir()))
							.get(0));
				} catch (Exception e1) {
					BowlerStudioController.highlightException(source, e1);
				}

			}
		}.start();
	}

	private void prepAllItems(ObservableList<MenuItem> items, EventHandler<MouseEvent> exited,
			EventHandler<MouseEvent> entered) {
		for (MenuItem item : items) {
			if (Menu.class.isInstance(item)) {
				Menu m = (Menu) item;
				prepAllItems(m.getItems(), exited, entered);
			} else {
				item.addEventHandler(MouseEvent.MOUSE_EXITED, entered);
				item.addEventHandler(MouseEvent.MOUSE_ENTERED, entered);
			}

		}
	}

	public WritableImage saveViewToPng(File f, int w, int h) {
		String fName = f.getAbsolutePath();
		if (!fName.toLowerCase().endsWith(".png")) {
			fName += ".png";
		}
		final String finalName = fName;
		final java.util.concurrent.atomic.AtomicReference<WritableImage> result = new java.util.concurrent.atomic.AtomicReference<>();
		final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);

		BowlerStudio.runLater(() -> {
			boolean wpVis = getWorkplaneGroup().isVisible();
			getWorkplaneGroup().setVisible(false);
			SubScene sub = getSubScene();
			double subW = sub.getWidth();
			double subH = sub.getHeight();

			// Snapshot at native SubScene resolution first
			SnapshotParameters params = new SnapshotParameters();
			params.setDepthBuffer(true);
			params.setFill(javafx.scene.paint.Color.TRANSPARENT);

			PointLight snapshotLight = new PointLight(javafx.scene.paint.Color.color(0.8, 0.8, 0.8));
			snapshotLight.setConstantAttenuation(1);
			snapshotLight.setLinearAttenuation(0);
			snapshotLight.setQuadraticAttenuation(0);
			snapshotLight.setTranslateZ(-5000);
			AmbientLight snapshotAmbient = new AmbientLight(javafx.scene.paint.Color.color(0.1, 0.1, 0.1));
			getRoot().getChildren().addAll(snapshotLight, snapshotAmbient);

			WritableImage native_ = new WritableImage((int) subW, (int) subH);
			try {
				sub.snapshot(params, native_);

				// Now scale/crop in 2D using a Canvas — no 3D distortion
				// Scale so shortest axis fills the target (cover/crop behavior)
				double scale = Math.max((double) w / subW, (double) h / subH);
				double scaledW = subW * scale;
				double scaledH = subH * scale;

				// Centre-crop offset in scaled space
				double cropX = (scaledW - w) / 2.0;
				double cropY = (scaledH - h) / 2.0;

				javafx.scene.canvas.Canvas canvas = new javafx.scene.canvas.Canvas(w, h);
				javafx.scene.canvas.GraphicsContext gc = canvas.getGraphicsContext2D();
				// drawImage with source crop + dest size does scale+crop in one call
				gc.drawImage(native_, cropX / scale, cropY / scale, // source top-left in native image coords
						w / scale, h / scale, // source region size in native image coords
						0, 0, // dest top-left
						w, h); // dest size

				// Snapshot the 2D canvas to get the final WritableImage
				SnapshotParameters canvasParams = new SnapshotParameters();
				canvasParams.setFill(javafx.scene.paint.Color.TRANSPARENT);
				WritableImage snapshot = new WritableImage(w, h);
				canvas.snapshot(canvasParams, snapshot);

				ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(snapshot, null), "png", new File(finalName));
				result.set(snapshot);
			} catch (Throwable ex) {
				com.neuronrobotics.sdk.common.Log.error(ex);
			} finally {
				getRoot().getChildren().removeAll(snapshotLight, snapshotAmbient);
				latch.countDown();
			}
			getWorkplaneGroup().setVisible(wpVis);
		});

		try {
			latch.await(1, java.util.concurrent.TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			com.neuronrobotics.sdk.common.Log.error(e);
		}

		WritableImage img = result.get();
		return img != null ? img : new WritableImage(10, 10);
	}

	private static int webColorToArgb(Color color) {
		return (int) (color.getOpacity() * 255) << 24 | (int) (color.getRed() * 255) << 16
				| (int) (color.getGreen() * 255) << 8 | (int) (color.getBlue() * 255);
	}

	// private static Color argbToColor(int argb) {
	// return Color.color(((argb >> 16) & 0xFF) / 255.0, ((argb >> 8) & 0xFF) /
	// 255.0, (argb & 0xFF) / 255.0,
	// ((argb >> 24) & 0xFF) / 255.0);
	// }

	public void setThemeColors(Color key) {

		// Primary color from CSS
		setGridKey(key);

		double h = key.getHue();
		double s = key.getSaturation();
		double b = key.getBrightness();

		// Darker accent
		Color dark = Color.hsb(h, Math.min(1.0, s * 1.10), Math.max(0.0, b * 0.65), key.getOpacity());

		// Lighter accent
		Color light = Color.hsb(h, Math.max(0.0, s * 0.60), Math.min(1.0, b * 1.05), key.getOpacity());

		setGridColor(dark);
		setLightGrid(light);
		updateGrids();
	}

	public static void updateRulerColor(Color c) {
		BowlerKernel.runLater(() -> {
			phongMaterialRuler.setDiffuseColor(c);
			phongMaterialRuler.setSpecularColor(c);
		});
	}

	public void updateGrids() {
		for (GridHolder gh : grids) {
			makeGrid(gh);
		}
	}

	// Create textured work-plane based on tiles of custom size
	public GridHolder createTexturedWorkplane(double xSizeMM, double ySizeMM) {
		GridHolder gh = new GridHolder();
		gh.xSizeMM = xSizeMM;
		gh.ySizeMM = ySizeMM;

		makeGrid(gh);
		grids.add(gh);
		return gh;
	}

	private static Color argbToColor(int argb) {
		return Color.color(((argb >> 16) & 0xFF) / 255.0, ((argb >> 8) & 0xFF) / 255.0, (argb & 0xFF) / 255.0,
				((argb >> 24) & 0xFF) / 255.0);
	}

	// Fill every pixel with the background colour plus a random brightness jitter
	// in [0-100%], so the work plane looks like a real surface instead of flat
	// colour. Shared by the work plane texture and the grid texture overlay.
	// `alpha` is baked into each pixel (0-255) so the texture itself carries its
	// opacity; the material diffuse colour is then fully opaque.
	private static void applyWorkplaneNoise(int[] pixels, int baseArgb, int noisePercent, int alpha) {
		Random rnd = new Random();
		int r = (baseArgb >> 16) & 0xFF;
		int g = (baseArgb >> 8) & 0xFF;
		int b = baseArgb & 0xFF;
		for (int i = 0; i < pixels.length; i++) {
			int n = 100 + rnd.nextInt(noisePercent + 1) - (noisePercent / 2);
			pixels[i] = (alpha << 24) | (Math.min(255, (r * n) / 100) << 16) | (Math.min(255, (g * n) / 100) << 8)
					| (Math.min(255, (b * n) / 100));
		}
	}

	// Create textured work-plane based on tiles of custom size
	public static MeshView createTexturedWorkplaneTexture(double xSizeMM, double ySizeMM) {

		// Build square textured tile in MM
		final float TILE_SIZE_MM = 10.0f;
		final int TILE_BIG_GRID_PX = 200;

		// Upscale work plane texture
		final int wpUpscale = 4;

		// setLightGrid(Color.web("#3838A8"));
		int wpColor = webColorToArgb(getLightGrid()); // Higher is lighter color
		// setGridColor();
		int grid1Color = webColorToArgb(getGridColor());
		// setGridKey();
		int grid10Color = webColorToArgb(getGridKey());

		float workplaneX = (float) xSizeMM;
		float workplaneY = (float) ySizeMM;

		final float TILE_HALF_PIXEL_SIZE = TILE_SIZE_MM / (TILE_BIG_GRID_PX * 2);

		// Calculate texture offsets. Note X and Y are swapped in the 3D view
		float xTextureOffset = (float) ((int) (ySizeMM / (TILE_SIZE_MM * 2)) - ySizeMM / (TILE_SIZE_MM * 2));
		float yTextureOffset = (float) ((int) (xSizeMM / (TILE_SIZE_MM * 2)) - xSizeMM / (TILE_SIZE_MM * 2));

		int[] src = new int[TILE_BIG_GRID_PX * TILE_BIG_GRID_PX];

		// Add some noise to make the work plane look real
		applyWorkplaneNoise(src, wpColor, WORKPLANE_NOISE_PERCENT, (int) (WORKPLANE_OPACITY * 255));

		// Scale up with nearest neighbor algorithm
		int upscaledX = TILE_BIG_GRID_PX * wpUpscale;
		int upscaledY = TILE_BIG_GRID_PX * wpUpscale;
		WritableImage tile = new WritableImage(upscaledX, upscaledY);
		PixelWriter pw = tile.getPixelWriter();

		for (int y = 0; y < upscaledY; y++) {
			int sy = y / wpUpscale;
			for (int x = 0; x < upscaledX; x++) {
				int sx = x / wpUpscale;
				pw.setArgb(x, y, src[sy * TILE_BIG_GRID_PX + sx]);
			}
		}

		// Create the work plane material
		PhongMaterial material = new PhongMaterial();

		// Set work plane texture
		material.setDiffuseMap(tile);

		// Opacity is now baked into the texture pixels (see applyWorkplaneNoise), so
		// the material is fully opaque: the transparent surface and solid grid render
		// at their baked opacity, not multiplied again.
		Color transWhite = new Color(1, 1, 1, 1.0);
		material.setDiffuseColor(transWhite); // Work plane color
		material.setSpecularColor(Color.BLACK); // No shiny spots

		// Create the work plane outline material
		PhongMaterial material2 = new PhongMaterial();
		WritableImage outlineImage = new WritableImage(1, 1);
		outlineImage.getPixelWriter().setColor(0, 0, argbToColor(grid10Color));
		material2.setDiffuseMap(outlineImage);
		material2.setDiffuseColor(transWhite); // Work plane color
		material2.setSpecularColor(Color.BLACK); // No shiny spots
		// material2.setSelfIlluminationMap(selfIlluminationImage);

		// Create the work plane mesh, draw at slight offset to align pixel to line
		// centre
		TriangleMesh topMesh = new TriangleMesh();
		topMesh.getPoints().setAll(-workplaneX / 2 - TILE_HALF_PIXEL_SIZE, -workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f,
				workplaneX / 2 - TILE_HALF_PIXEL_SIZE, -workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f,
				workplaneX / 2 - TILE_HALF_PIXEL_SIZE, workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f,
				-workplaneX / 2 - TILE_HALF_PIXEL_SIZE, workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f);

		// Map texture to mesh
		topMesh.getTexCoords().setAll(xTextureOffset, yTextureOffset, // bottom-left
				xTextureOffset, yTextureOffset + workplaneX / TILE_SIZE_MM, // top-left
				xTextureOffset + workplaneY / TILE_SIZE_MM, yTextureOffset + workplaneX / TILE_SIZE_MM, // top-right
				xTextureOffset + workplaneY / TILE_SIZE_MM, yTextureOffset); // bottom-right

		topMesh.getFaces().setAll(0, 0, 1, 1, 2, 2, 0, 0, 2, 2, 3, 3);

		MeshView topView = new MeshView(topMesh);
		topView.setMaterial(material);
		topView.setBlendMode(BlendMode.SRC_OVER);
		topView.setCullFace(CullFace.NONE);

		return topView;
	}

	// Create a crisp-edged grid mesh built from solid quads (no texture
	// filtering, so no partial-alpha fringes at the edges). gridSpacingMM is
	// the physical spacing between drawn lines; skipSpacingMM, if > 0, leaves
	// out lines that line up with a multiple of that spacing (0 = skip none)
	// so a coarser grid drawn underneath shows through. lineWidthPx is the
	// thickness in old texture-pixel units (0.05mm/px).
	public static MeshView createGridLinesMesh(double xSizeMM, double ySizeMM, double gridSpacingMM,
			double skipSpacingMM, int lineWidthPx, Color color) {

		final float PIXEL_SIZE_MM = 0.05f; // 0.05mm/px, matches the old textures
		final float lineWidthMM = lineWidthPx * PIXEL_SIZE_MM;

		float workplaneX = (float) xSizeMM;
		float workplaneY = (float) ySizeMM;
		float halfX = workplaneX / 2;
		float halfY = workplaneY / 2;

		GridLineMeshBuilder lines = new GridLineMeshBuilder();
		float halfWidth = lineWidthMM / 2f;

		// Number of grid steps per skip period (0 = never skip)
		int skipEvery = (skipSpacingMM > 0) ? (int) Math.round(skipSpacingMM / gridSpacingMM) : 0;

		// Vertical lines: step across X, each line spans the full Y extent
		int xStartIdx = (int) Math.ceil(-halfX / gridSpacingMM);
		int xEndIdx = (int) Math.floor(halfX / gridSpacingMM);
		for (int i = xStartIdx; i <= xEndIdx; i++) {
			if (skipEvery > 0 && Math.floorMod(i, skipEvery) == 0)
				continue;
			float x = (float) (i * gridSpacingMM);
			lines.addQuad(x - halfWidth, -halfY, x + halfWidth, halfY);
		}

		// Horizontal lines: step across Y, each line spans the full X extent
		int yStartIdx = (int) Math.ceil(-halfY / gridSpacingMM);
		int yEndIdx = (int) Math.floor(halfY / gridSpacingMM);
		for (int i = yStartIdx; i <= yEndIdx; i++) {
			if (skipEvery > 0 && Math.floorMod(i, skipEvery) == 0)
				continue;
			float y = (float) (i * gridSpacingMM);
			lines.addQuad(-halfX, y - halfWidth, halfX, y + halfWidth);
		}

		return lines.buildMeshView(color);
	}

	// Create a single textured quad carrying the work plane background plus the
	// same grid pattern (from a tiling 10mm texture). A lone quad is much cheaper
	// to render and is swapped in while the camera is moving; the crisp line
	// geometry is swapped back in once the camera stops.
	public static MeshView createGridTextureMesh(double xSizeMM, double ySizeMM, double gridSpacingMM,
			double skipSpacingMM, int lineWidthPx, Color color, Color majorColor) {

		// Square textured tile in MM
		final float TILE_SIZE_MM = 10.0f;
		final int TILE_BIG_GRID_PX = 200;
		final float PIXEL_SIZE_MM = TILE_SIZE_MM / TILE_BIG_GRID_PX; // 0.05mm/px

		final int gridSpacingPx = (int) Math.round(gridSpacingMM / PIXEL_SIZE_MM);
		final int skipSpacingPx = (int) Math.round(skipSpacingMM / PIXEL_SIZE_MM);

		// Bake each colour (including its style opacity) into the texture: minor lines
		// keep their partial opacity, major lines are baked fully opaque.
		int argb = webColorToArgb(color);
		int majorArgb = webColorToArgb(majorColor);

		float workplaneX = (float) xSizeMM;
		float workplaneY = (float) ySizeMM;

		final float TILE_HALF_PIXEL_SIZE = TILE_SIZE_MM / (TILE_BIG_GRID_PX * 2);

		// Calculate texture offsets. Note X and Y are swapped in the 3D view
		float xTextureOffset = (float) ((int) (ySizeMM / TILE_SIZE_MM) - ySizeMM / TILE_SIZE_MM);
		float yTextureOffset = (float) ((int) (xSizeMM / TILE_SIZE_MM) - xSizeMM / TILE_SIZE_MM);

		int[] src = new int[TILE_BIG_GRID_PX * TILE_BIG_GRID_PX];

		// Work plane background, same noise as the work plane texture. Baked at the
		// work-plane opacity so the surface stays transparent; grid lines below are
		// baked at their own opacity.
		applyWorkplaneNoise(src, webColorToArgb(getLightGrid()), WORKPLANE_NOISE_PERCENT,
				(int) (WORKPLANE_OPACITY * 255));

		for (int i = 0; i < TILE_BIG_GRID_PX; i += gridSpacingPx) {
			// Major (coarser) lines are drawn wider and use the fully-opaque major colour.
			boolean major = skipSpacingPx > 0 && (i % skipSpacingPx) == 0;
			int width = major ? lineWidthPx + SKIPPED_LINE_WIDTH_BONUS_PX : lineWidthPx;
			int lineArgb = major ? majorArgb : argb;
			int start = i - width / 2;
			for (int w = 0; w < width; w++) {
				// Wrap lines that straddle the tile seam so they tile seamlessly
				int x = Math.floorMod(start + w, TILE_BIG_GRID_PX);
				for (int y = 0; y < TILE_BIG_GRID_PX; y++) {
					src[y * TILE_BIG_GRID_PX + x] = lineArgb; // vertical line
					src[x * TILE_BIG_GRID_PX + y] = lineArgb; // horizontal line
				}
			}
		}

		WritableImage tile = new WritableImage(TILE_BIG_GRID_PX, TILE_BIG_GRID_PX);
		PixelWriter pw = tile.getPixelWriter();
		for (int y = 0; y < TILE_BIG_GRID_PX; y++) {
			for (int x = 0; x < TILE_BIG_GRID_PX; x++) {
				pw.setArgb(x, y, src[y * TILE_BIG_GRID_PX + x]);
			}
		}

		PhongMaterial material = new PhongMaterial();
		material.setDiffuseMap(tile);
		// Opacity is baked into the texture pixels now, so the material is fully
		// opaque:
		// grid lines render solid and the background stays transparent.
		material.setDiffuseColor(Color.WHITE);
		material.setSpecularColor(Color.BLACK); // No shiny spots

		// Create the work plane mesh, draw at slight offset to align pixel to line
		// centre
		TriangleMesh topMesh = new TriangleMesh();
		topMesh.getPoints().setAll(-workplaneX / 2 - TILE_HALF_PIXEL_SIZE, -workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f,
				workplaneX / 2 - TILE_HALF_PIXEL_SIZE, -workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f,
				workplaneX / 2 - TILE_HALF_PIXEL_SIZE, workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f,
				-workplaneX / 2 - TILE_HALF_PIXEL_SIZE, workplaneY / 2 - TILE_HALF_PIXEL_SIZE, 0f);

		// Map texture to mesh
		topMesh.getTexCoords().setAll(xTextureOffset, yTextureOffset, // bottom-left
				xTextureOffset, yTextureOffset + workplaneX / TILE_SIZE_MM, // top-left
				xTextureOffset + workplaneY / TILE_SIZE_MM, yTextureOffset + workplaneX / TILE_SIZE_MM, // top-right
				xTextureOffset + workplaneY / TILE_SIZE_MM, yTextureOffset); // bottom-right

		topMesh.getFaces().setAll(0, 0, 1, 1, 2, 2, 0, 0, 2, 2, 3, 3);

		MeshView topView = new MeshView(topMesh);
		topView.setMaterial(material);
		topView.setBlendMode(BlendMode.SRC_OVER);
		topView.setCullFace(CullFace.NONE);
		return topView;
	}

	private static Color styleGridColor(Color base, String prefix, double defaultBrightness) {
		double brightness = Math.max(0.0,
				SceneStyleConfig.getDouble(prefix + ".brightnessMultiplier", defaultBrightness));
		double opacity = Math.max(0.0, SceneStyleConfig.getDouble(prefix + ".opacityMultiplier", 1.0));

		return Color.color(SceneStyleConfig.clamp01(base.getRed() * brightness),
				SceneStyleConfig.clamp01(base.getGreen() * brightness),
				SceneStyleConfig.clamp01(base.getBlue() * brightness),
				SceneStyleConfig.clamp01(base.getOpacity() * opacity));
	}

	private static int gridLineWidthPx(String key, int fallback) {
		return Math.max(1, (int) Math.round(SceneStyleConfig.getDouble(key, fallback)));
	}

	public static void makeGrid(GridHolder gh) {
		Log.debug("Grid colors \n" + gridKey + "\n" + gridColor + "\n" + lightGrid);
		gh.backgroundView.getChildren().clear();
		gh.outlineView.getChildren().clear();
		gh.bigGridView.getChildren().clear();
		gh.smallGridView.getChildren().clear();
		float workplaneX = (float) gh.xSizeMM;
		float workplaneY = (float) gh.ySizeMM;
		float halfX = workplaneX / 2;
		float halfY = workplaneY / 2;

		Color grid1Color = styleGridColor(getGridColor(), "grid.small", 0.85);
		Color grid10Color = styleGridColor(getGridKey(), "grid.major", 1.0);

		int grid1LineWidthPx = gridLineWidthPx("grid.small.lineWidthPx", 2);
		int grid10LineWidthPx = gridLineWidthPx("grid.major.lineWidthPx", 4);
		Affine gridOffset = new Affine();
		gridOffset.setTz(SceneStyleConfig.getDouble("grid.small.zOffsetMm", -0.05));
		// MeshView bigGridView = bigLines.buildMeshView(grid10Color);
		// MeshView smallGrid = smallLines.buildMeshView(grid1Color);
		// smallGrid.getTransforms().addAll(gridOffset, gh.mmOffset, gh.SNAP1x);
		// bigGridView.getTransforms().addAll(gh.SNAP10x);
		// Outer border — same geometry as before, now a plain solid-color material
		// instead of a 1x1-pixel "fake texture" trick.
		final float OUT = 2.0f; // outwards mm
		final float IN = 0.0f; // inwards mm

		TriangleMesh outlineMesh = new TriangleMesh();
		outlineMesh.getPoints().setAll(
				// inside
				IN - halfX, IN - halfY, 0f, -IN + halfX, IN - halfY, 0f, -IN + halfX, -IN + halfY, 0f, IN - halfX,
				-IN + halfY, 0f,
				// outside
				-OUT - halfX, -OUT - halfY, 0f, OUT + halfX, -OUT - halfY, 0f, OUT + halfX, OUT + halfY, 0f,
				-OUT - halfX, OUT + halfY, 0f);
		outlineMesh.getTexCoords().setAll(0f, 0f);

		outlineMesh.getFaces().setAll(0, 0, 4, 0, 5, 0, 0, 0, 5, 0, 1, 0, // bottom
				1, 0, 5, 0, 6, 0, 1, 0, 6, 0, 2, 0, // right
				2, 0, 6, 0, 7, 0, 2, 0, 7, 0, 3, 0, // top
				3, 0, 7, 0, 4, 0, 3, 0, 4, 0, 0, 0); // left

		PhongMaterial outlineMaterial = new PhongMaterial();
		outlineMaterial.setDiffuseColor(grid10Color);
		outlineMaterial.setSpecularColor(Color.BLACK);

		MeshView outlineView = new MeshView(outlineMesh);
		outlineView.setMaterial(outlineMaterial);
		outlineView.setBlendMode(BlendMode.SRC_OVER);
		outlineView.setCullFace(CullFace.NONE);
		outlineView.getTransforms().addAll(gh.SNAP10x);

		// Reuse the pick surface so workplane mouse filters survive grid updates.
		MeshView backgroundView = gh.getIntersectionNode();
		MeshView updatedBackground = createTexturedWorkplaneTexture(gh.xSizeMM, gh.ySizeMM);
		if (backgroundView == null) {
			backgroundView = updatedBackground;
		} else {
			backgroundView.setMesh(updatedBackground.getMesh());
			backgroundView.setMaterial(updatedBackground.getMaterial());
		}
		// Large grid first, small grid after. Each grid is built twice: crisp 3D
		// line geometry and a single textured quad. Both stay in memory; the
		// textured quads are swapped in while the camera moves, the line geometry
		// when it stops.
		MeshView grid10Lines = createGridLinesMesh(gh.xSizeMM, gh.ySizeMM, 10.0, 0, grid10LineWidthPx, grid10Color);
		MeshView grid1Lines = createGridLinesMesh(gh.xSizeMM, gh.ySizeMM, 1.0, 10.0, grid1LineWidthPx, grid1Color);
		MeshView grid1Texture = createGridTextureMesh(gh.xSizeMM, gh.ySizeMM, 1.0, 10.0, grid1LineWidthPx, grid1Color,
				grid10Color);
		// Scale each grid by its own snap Scale (driven by setSnap); the small grid
		// additionally follows the mm offset of the workplane.
		double gridAlignment = 0.025;
		Affine nrToAffine = TransformFactory.nrToAffine(new TransformNR(gridAlignment, gridAlignment, 0));
		grid10Lines.getTransforms().addAll(gh.SNAP10x);
		grid1Lines.getTransforms().addAll(gridOffset, gh.SNAP1x);
		grid1Texture.getTransforms().addAll(gridOffset, gh.SNAP1x, nrToAffine);
		// Solid background rectangle, spanning the full workplane
		gh.backgroundView.getChildren().addAll(grid1Texture, backgroundView);
		gh.outlineView.getChildren().add(outlineView);
		gh.bigGridView.getChildren().addAll(grid10Lines);
		gh.smallGridView.getChildren().addAll(grid1Lines);

		gh.setGridViews(grid10Lines, grid1Lines, backgroundView, grid1Texture);
		outlineView.setMouseTransparent(true);
	}

	/**
	 * Batches a set of axis-aligned rectangular line segments (flat quads in the XY
	 * plane, z = 0) into a single TriangleMesh, so each color/weight of grid line
	 * renders as one MeshView instead of one MeshView per line.
	 */
	private static class GridLineMeshBuilder {
		private final List<Float> points = new ArrayList<>();
		private final List<Integer> faces = new ArrayList<>();

		void addQuad(float x0, float y0, float x1, float y1) {
			int base = points.size() / 3;
			points.add(x0);
			points.add(y0);
			points.add(0f);
			points.add(x1);
			points.add(y0);
			points.add(0f);
			points.add(x1);
			points.add(y1);
			points.add(0f);
			points.add(x0);
			points.add(y1);
			points.add(0f);

			// dummy texcoord index (0) for every vertex — material has no diffuse map
			faces.add(base);
			faces.add(0);
			faces.add(base + 1);
			faces.add(0);
			faces.add(base + 2);
			faces.add(0);

			faces.add(base);
			faces.add(0);
			faces.add(base + 2);
			faces.add(0);
			faces.add(base + 3);
			faces.add(0);
		}

		MeshView buildMeshView(Color color) {
			TriangleMesh mesh = new TriangleMesh();

			float[] pts = new float[points.size()];
			for (int i = 0; i < pts.length; i++)
				pts[i] = points.get(i);
			mesh.getPoints().setAll(pts);

			mesh.getTexCoords().setAll(0f, 0f);

			int[] faceArr = new int[faces.size()];
			for (int i = 0; i < faceArr.length; i++)
				faceArr[i] = faces.get(i);
			mesh.getFaces().setAll(faceArr);

			PhongMaterial material = new PhongMaterial();
			material.setDiffuseColor(color);
			material.setSpecularColor(Color.BLACK);

			MeshView view = new MeshView(mesh);
			view.setMaterial(material);
			view.setBlendMode(BlendMode.SRC_OVER);
			view.setCullFace(CullFace.NONE);
			return view;
		}
	}

	/**
	 * Builds the scene.
	 */
	private void buildScene() {
		world.ry.setAngle(-90); // point z upwards
		world.ry.setAngle(180); // arm out towards user
		BowlerStudio.runLater(() -> getRoot().getChildren().add(world));
	}

	public void hideHand() {
		handGroup.getChildren().remove(handMesh);
	}

	public void showHand() {
		handGroup.getChildren().add(handMesh);
	}

	/**
	 * Builds the camera.
	 */
	private void buildCamera(boolean addHand, CSG handMeshIn) {

		// Setup scene illumination
		cameraGroup.getChildren().setAll(camera);

		String lightingMode = SceneStyleConfig.getString("lighting.mode", "stable").toLowerCase(Locale.ROOT);
		boolean kevinLighting = lightingMode.equals("kevin");

		final PointLight follow;

		if (kevinLighting) {
			// Original BowlerStudio lighting:
			// three point lights, with the third following the camera.
			addPointLight(1000, 0, 500);
			addPointLight(-1000, 0, -500);
			follow = addPointLight(1000, -1000, 1000);

			ambientLight = new AmbientLight(Color.color(0.1, 0.1, 0.1));
			ambientLight.getScope().addAll(userGroup);
		} else {
			// Stable lighting:
			// fixed world-space lights keep shading independent of camera rotation.
			follow = null;

			double ambient = SceneStyleConfig.clamp01(SceneStyleConfig.getDouble("lighting.ambient", 0.47));
			ambientLight = new AmbientLight(Color.color(ambient, ambient, ambient));
			ambientLight.getScope().addAll(userGroup, lookGroup, handGroup);

			addSceneDirectionalLight("key", true, 0.52, -0.80, -1.00, -0.45);
			addSceneDirectionalLight("fill", true, 0.16, 0.65, -0.10, -0.25);
			addSceneDirectionalLight("rim", true, 0.08, 0.20, 0.90, -0.15);
		}

		controlLight = new AmbientLight(
				Color.color(controlsLightIntensity, controlsLightIntensity, controlsLightIntensity));

		world.getChildren().addAll(ambientLight, controlLight);

		if (kevinLighting) {
			// Match the original BowlerStudio light scopes.
			controlLight.getScope().addAll(controlHandleGroup, lookGroup, customWorkplaneGroupSolid,
					customWorkplaneGroupTransparent, rulerGroup, axisGroup);
		} else {
			// Object lighting is independent from controls and workplane lighting.
			controlLight.getScope().addAll(controlHandleGroup, customWorkplaneGroupSolid,
					customWorkplaneGroupTransparent, rulerGroup, axisGroup);
		}

		handMesh = handMeshIn.getMesh();
		handMesh.setViewOrder(-100);

		if (addHand)
			showHand();

		camera.setNearClip(0.1);
		// camera.setFarClip(1000.0); // this is set in VirtualCameraMobileBase
		getSubScene().setCamera(camera);

		// Flip the camera upside down
		camera.setRotationAxis(Rotate.Z_AXIS);
		camera.setRotate(180);

		camera.setDepthTest(DepthTest.ENABLE);
		Scale handScaleTF = new Scale();
		setVirtualcam(new VirtualCameraMobileBase(camera, handGroup, handScaleTF, this, name));
		VirtualCameraFactory.setFactory(new IVirtualCameraFactory() {
			@Override
			public AbstractImageProvider getVirtualCamera() {
				throw new RuntimeException("No virtual camera available!");
			}
		});

		// TODO reorient the start camera
		BowlerStudio.runLater(() -> {
			getFlyingCamera().setGlobalToFiducialTransform(defaultCameraView);
		});
		getFlyingCamera().addListener(new ICameraChangeListener() {

			@Override
			public void onChange(VirtualCameraMobileBase camera) {
				TransformNR cf = camera.getCamerFrame();
				if (workplaneGroup == null)
					return;

				// Only show the 1mm grid when zoomed in close enough
				int zoomDepth = (int) camera.getZoomDepth();
				if (getFlyingCamera().isOrthographic())
					zoomDepth = (int) (zoomDepth / getFlyingCamera().getZoomScale());
				double smallGridVisibleZoomDepth = Math.max(0.0,
						SceneStyleConfig.getDouble("grid.small.visibleZoomDepth", 350.0));
				boolean showSmallGrid = Math.abs(zoomDepth) < smallGridVisibleZoomDepth;

				// Keep the hand the same size on screen. In perspective the hand sits at
				// the zoom distance from the camera, so its apparent size falls off as
				// 1/distance; scaling it by the distance cancels that (1.0 at
				// HAND_REFERENCE_DISTANCE mm). Orthographic projection ignores depth, so
				// the hand keeps its size there already.
				final double handScale = Math.abs(zoomDepth) / HAND_REFERENCE_DISTANCE;
				BowlerStudio.runLater(() -> {
					handScaleTF.setX(handScale);
					handScaleTF.setY(handScale);
					handScaleTF.setZ(handScale);
				});

				// Log.debug("Camera zoom = " + zoomDepth +" visable: "+showSmallGrid);
				for (GridHolder gh : grids) {
					if (gh.getLastZoomDepth() != zoomDepth) {
						gh.setLastZoomDepth(zoomDepth);
						gh.setSmallGridVis(showSmallGrid);
					}
				}
				// Apply the configured moving-camera grid mode and restore the still
				// representation after camera motion settles.
				updateGridMotion();
				// Log.debug("Placing grid "+x +" , "+y);
			}
		});
		if (follow != null) {
			camera.localToSceneTransformProperty().addListener((obs, oldT, newT) -> {
				final float distanceBehindCamera = 10000;
				Point3D p = camera.localToScene(1000, 500, -distanceBehindCamera);
				follow.setTranslateX(-p.getX());
				follow.setTranslateY(p.getY());
				follow.setTranslateZ(-p.getZ());
			});
		}

	}

	// Camera changes may arrive off the FX thread. Keep the motion state and
	// settle timer on the FX thread, then let GridHolder apply the configured
	// major/all/texture/hidden rendering mode.
	private void updateGridMotion() {
		BowlerStudio.runLater(() -> {
			setToMovingMode(true);
			handGroup.setVisible(true);
			if (gridHideTimer == null) {
				gridHideTimer = new PauseTransition(Duration.millis(GRID_HIDE_SETTLE_MS));
				gridHideTimer.setOnFinished(e -> {
					setToMovingMode(false);
					handGroup.setVisible(false);
				});
			}
			gridHideTimer.playFromStart();
		});
	}

	public void setToMovingMode(boolean val) {
		for (GridHolder gh : grids)
			if (gh.cameraMoving != val)
				gh.setCameraMoving(val);
	}

	private void addSceneDirectionalLight(String name, boolean defaultEnabled, double defaultIntensity, double defaultX,
			double defaultY, double defaultZ) {

		String prefix = "lighting." + name + ".";

		if (!SceneStyleConfig.getBoolean(prefix + "enabled", defaultEnabled))
			return;

		double intensity = SceneStyleConfig.clamp01(SceneStyleConfig.getDouble(prefix + "intensity", defaultIntensity));

		double x = SceneStyleConfig.getDouble(prefix + "x", defaultX);
		double y = SceneStyleConfig.getDouble(prefix + "y", defaultY);
		double z = SceneStyleConfig.getDouble(prefix + "z", defaultZ);

		Point3D direction = new Point3D(x, y, z);

		if (direction.magnitude() < 1e-8) {
			Log.warning("Ignoring " + name + " light: direction vector is zero");
			return;
		}

		DirectionalLight light = new DirectionalLight(Color.color(intensity, intensity, intensity));
		light.setDirection(direction.normalize());
		light.getScope().addAll(userGroup, lookGroup, handGroup);
		world.getChildren().add(light);
	}

	private PointLight addPointLight(int value, int value2, int value3) {
		PointLight cameraLight = new PointLight(
				Color.color(pointLightIntensity, pointLightIntensity, pointLightIntensity));
		cameraLight.setConstantAttenuation(1);
		cameraLight.setLinearAttenuation(0);
		cameraLight.setQuadraticAttenuation(0);
		cameraLight.setLightOn(true);
		world.getChildren().add(cameraLight);
		// listener keeps the light at the camera

		cameraLight.setTranslateX(value);

		cameraLight.setTranslateY(value2);

		cameraLight.setTranslateZ(value3);
		Log.debug("Light Location " + value + " " + value2 + " " + value3);
		cameraLight.getScope().addAll(userGroup, controlHandleGroup, lookGroup, handGroup);
		return cameraLight;
	}

	/**
	 * Gets the camera field of view property.
	 *
	 * @return the camera field of view property
	 */
	// public DoubleProperty getCameraFieldOfViewProperty() {
	// return camera.fieldOfViewProperty();
	// }

	/**
	 * Builds the axes.
	 *
	 * @param showAxes
	 */
	private void buildAxes(boolean showAxes) {

		try {
			// Create the rulers
			double scale = 1;
			Affine xRuler = new Affine();
			xRuler.appendScale(scale, scale, scale);
			xRuler.appendRotation(180, 0, 0, 0, 1, 0, 0);
			Affine xRulerZoffset = new Affine();
			xRulerZoffset.setTz(-0.01); // Raise xRuler up a bit

			Affine yRuler = new Affine();
			yRuler.appendScale(scale, scale, scale);
			yRuler.appendRotation(90, 0, 0, 0, 0, 0, 1);
			Affine yRulerZoffset = new Affine();
			yRulerZoffset.setTz(0.01); // Raise yRuler up a bit

			Affine zRuler = new Affine();
			zRuler.appendScale(scale, scale, scale);
			// zRuler.appendRotation(-180, 0, 0, 0, 1, 0, 0);
			// zRuler.appendRotation( -90, 0, 0, 0, 0, 0, 1);
			// zRuler.appendRotation( 90, 0, 0, 0, 0, 1, 0);
			// zRuler.appendRotation(-180, 0, 0, 0, 1, 0, 0);
			zRuler.appendRotation(120, 0, 0, 0, 1, -1, 1);

			// Create the workplane
			// workplaneGroup = createGridMesh(1000, 1000, 20);
			workplaneGroup = createTexturedWorkplane(1000, 1000);
			// Change only the main ground fill, leaving the pick surface in place.
			double groundOpacity = SceneStyleConfig.getDouble("grid.ground.renderOpacity", 1.0);
			workplaneGroup.getIntersectionNode().setOpacity(SceneStyleConfig.clamp01(groundOpacity));
			boolean selected = (showRuler != null) ? showRuler.isSelected() : true;

			Axis axes = new Axis(showAxes ? selected : false);

			// Lower XY-axes a bit
			Affine axisOffset = new Affine();
			axisOffset.setTz(-0.01);
			axes.getTransforms().add(axisOffset);

			BowlerStudio.runLater(() -> {

				Node xrulerImage = MakeRuler.createRuler(true, phongMaterialRuler);
				Node yrulerImage = MakeRuler.createRuler(false, phongMaterialRuler);
				Node zrulerImage = MakeRuler.createRuler(true, phongMaterialRuler);

				xrulerImage.getTransforms().addAll(getRulerInWorkplaneOffset(), getRulerOffset(), xRuler,
						xRulerZoffset);
				yrulerImage.getTransforms().addAll(getRulerInWorkplaneOffset(), getRulerOffset(), yRuler,
						yRulerZoffset);
				zrulerImage.getTransforms().addAll(getRulerInWorkplaneOffset(), getRulerOffset(), zRuler);

				rulerGroup.getChildren().addAll(xrulerImage, yrulerImage, zrulerImage);
				gridGroup.getChildren().addAll(rulerGroup);

				Affine groundPlacement = new Affine();
				groundPlacement.setTz(-1);
				// groundGroup.setOpacity(.5);
				groundGroup = new Group();
				groundGroup.getTransforms().add(groundPlacement);

				cameraGroup.getChildren().add(getVirtualcam().getCameraFrame());

				if (showAxes) {
					gridGroup.getChildren().addAll(axes, groundGroup);
					showAxis();
					customWorkplaneGroupSolid.getChildren().add(workplaneGroup.bigGridView);
					customWorkplaneGroupSolid.getChildren().add(workplaneGroup.smallGridView);
					customWorkplaneGroupSolid.getChildren().add(workplaneGroup.outlineView);
					customWorkplaneGroupTransparent.getChildren().add(workplaneGroup.backgroundView);
				}

				// Count how many nodes are already present in the userGroup, they are not user
				// objects
				if (showAxes)
					SKIP_USERGROUP_NODES = userGroup.getChildren().size();
				// customWorkplaneGroup.setViewOrder(-1);
				// Create the world group
				cameraGroup.setDepthTest(DepthTest.ENABLE);
				handGroup.setVisible(false);
				cameraTrackingGroup.getChildren().setAll(cameraGroup);
				world.getChildren().addAll(lookGroup, axisGroup, customWorkplaneGroupSolid, cameraTrackingGroup,
						userGroup, customWorkplaneGroupTransparent, controlHandleGroup);
				controlLight.getScope().addAll(axisGroup, workplaneGroup.backgroundView, workplaneGroup.bigGridView,
						workplaneGroup.smallGridView, workplaneGroup.outlineView, workplaneGroup.backgroundWithGrid);

				// Use ambient illumination for workplanes and axes, ruler is black so no need
				// to illuminate
			});

		} catch (Exception e) {
			com.neuronrobotics.sdk.common.Log.error(e);
		}

	}

	public void groundToNormal() {
	}

	public void groundToPicking() {

	}

	public GridHolder getWorkplaneGroup() {
		return workplaneGroup;
	}

	// Add the control nodes (handles/edit boxes) at the end so they are always
	// visible
	public void addControlNode(Node n) {
		BowlerStudioModularFrame bowlerStudioModularFrame = BowlerStudioModularFrame.getBowlerStudioModularFrame();
		if (bowlerStudioModularFrame != null)
			bowlerStudioModularFrame.showCreatureLab();

		BowlerStudio.runLater(() -> {
			controlHandleGroup.getChildren().add(n);

		});
	}

	public void removeControlNode(Node n) {
		BowlerStudio.runLater(() -> {
			controlHandleGroup.getChildren().remove(n);
		});
	}

	// Check if the userGroup contains a node
	public boolean contains(Node n) {
		return userGroup.getChildren().contains(n);
	}

	// Add nodes to the userGroup
	public void addUserNode(Node n) {
		BowlerStudioModularFrame bowlerStudioModularFrame = BowlerStudioModularFrame.getBowlerStudioModularFrame();
		if (bowlerStudioModularFrame != null)
			bowlerStudioModularFrame.showCreatureLab();
		Color diffuseColor = null;
		if (MeshView.class.isInstance(n)) {
			MeshView mv = (MeshView) n;
			Material material = mv.getMaterial();
			if (PhongMaterial.class.isInstance(material)) {
				PhongMaterial mat = (PhongMaterial) material;
				diffuseColor = mat.getDiffuseColor();
			}
		}
		if (Rectangle.class.isInstance(n)) {
			Rectangle mv = (Rectangle) n;
			diffuseColor = (Color) mv.getFill();
		}
		if (diffuseColor != null)
			if (diffuseColor.getOpacity() < 1) {
				BowlerStudio.runLater(() -> userGroup.getChildren().add(n));
				return;
			}
		BowlerStudio.runLater(() -> userGroup.getChildren().add(0, n));
	}

	// Add nodes to the customWorkplaneGroup
	public void addCustomWorkplaneNode(GridHolder n) {
		BowlerStudioModularFrame bowlerStudioModularFrame = BowlerStudioModularFrame.getBowlerStudioModularFrame();
		if (bowlerStudioModularFrame != null)
			bowlerStudioModularFrame.showCreatureLab();
		BowlerStudio.runLater(() -> {
			customWorkplaneGroupSolid.getChildren().add(n.bigGridView);
			customWorkplaneGroupSolid.getChildren().add(n.smallGridView);
			customWorkplaneGroupSolid.getChildren().add(n.outlineView);
			customWorkplaneGroupTransparent.getChildren().add(0, n.backgroundView);
			controlLight.getScope().addAll(n.backgroundView, n.bigGridView, n.smallGridView, n.outlineView,
					n.backgroundWithGrid);
		});
	}

	public void addTransparentorkplaneNode(Node n) {

		BowlerStudio.runLater(() -> {
			customWorkplaneGroupSolid.getChildren().add(n);
		});
	}

	// Remove nodes from the userGroup
	public void removeUserNode(Node n) {
		BowlerStudio.runLater(() -> userGroup.getChildren().remove(n));
	}

	// Clear all object from the userGroup
	public void clearUserNode() {
		// new RuntimeException("Clearing all user nodes!");
		BowlerStudio.runLater(() -> userGroup.getChildren().clear());
	}

	public void showAxis() {
		BowlerStudio.runLater(() -> axisGroup.getChildren().add(gridGroup));
		for (MeshView a : axisMap.keySet()) {
			axisMap.get(a).show();
		}
	}

	public void hideAxis() {
		BowlerStudio.runLater(() -> axisGroup.getChildren().remove(gridGroup));
		for (MeshView a : axisMap.keySet()) {
			axisMap.get(a).hide();
		}
	}

	private void autoSpin() {
		try {
			long diff = System.currentTimeMillis() - getLastMosueMovementTime();
			if (spin != null)
				if (diff > timeForAutospin && spin.isSelected()) {
					// TODO start spinning
					double scale = 0.5;
					long finaSpeedScale = timeForAutospin + (timeForAutospin / 2);
					if (diff < finaSpeedScale) {
						double finaSpeedDiff = ((double) (finaSpeedScale - diff));
						double sineScale = (finaSpeedDiff / ((double) (timeForAutospin / 2)));
						scale = 1 - Math.sin(sineScale * (Math.PI / 2));
						moveCamera(new TransformNR(0, 0, 0, new RotationNR(0, 0.5 * scale, 0)));
					} else {
						moveCamera(autoSpinSpeed);
					}

				}
		} catch (Exception | Error e) {
			// com.neuronrobotics.sdk.common.Log.error(e);
		}

	}

	private double calculateAdaptiveOrbitFactor() {
		long now = System.nanoTime();
		double elapsed = (now - orbitLastDragNs) / 1.0e9;
		if (orbitLastDragNs == 0L || elapsed > 0.25) {
			orbitVelocityX = 0.0;
			orbitVelocityY = 0.0;
		}
		double dt = Math.max(0.001, Math.min(0.25, elapsed));
		orbitLastDragNs = now;
		double vx = mouseDeltaX / dt;
		double vy = mouseDeltaY / dt;
		double speed = Math.hypot(vx, vy);
		double previousSpeed = Math.hypot(orbitVelocityX, orbitVelocityY);
		double tauMs = Math.max(1.0, speed > previousSpeed ? orbitRiseMs : orbitFallMs);
		double blend = 1.0 - Math.exp(-dt * 1000.0 / tauMs);
		orbitVelocityX += blend * (vx - orbitVelocityX);
		orbitVelocityY += blend * (vy - orbitVelocityY);
		double filteredSpeed = Math.hypot(orbitVelocityX, orbitVelocityY);
		double halfSpeed = Math.max(1.0, orbitHalf);
		double min = Math.max(0.001, orbitMin);
		double max = Math.max(min, orbitMax);
		return min + (max - min) * filteredSpeed / (filteredSpeed + halfSpeed);
	}

	private void addMouseFilter(Node node, EventType<MouseEvent> type, EventHandler<? super MouseEvent> filter) {
		mouseHandlers.addFilter(node, type, filter);
	}

	private void addScrollFilter(Node node, EventType<ScrollEvent> type, EventHandler<? super ScrollEvent> filter) {
		mouseHandlers.addHandler(node, type, filter);
	}

	/** How many handlers are currently installed on {@code node}; 0 when none. */
	int installedHandlerCount(Node node) {
		return mouseHandlers.count(node);
	}

	/** Removes the handler set previously installed on {@code node}, if any. */
	private void removeMouseHandlers(Node node) {
		mouseHandlers.remove(node);
	}

	/**
	 * Handle mouse.
	 *
	 * @param scene the scene
	 */

	public void handleMouse(Node scene) {
		if (disabeControl) {
			com.neuronrobotics.sdk.common.Log.error("No mouse control added " + name);
			scene.setPickOnBounds(false);
			return;
		}

		// Drop any set installed earlier so a re-install cannot stack duplicates,
		// which would apply each drag delta twice.
		removeMouseHandlers(scene);

		com.neuronrobotics.sdk.common.Log.debug("Setting up Mouse Handelers " + name);
		addMouseFilter(scene, MouseEvent.MOUSE_CLICKED, event -> {
			resetMouseTime();
			if (getControlsMap().timeToCancel(event))
				cancelSelection();
		});

		addMouseFilter(scene, MouseEvent.MOUSE_PRESSED, new EventHandler<MouseEvent>() {

			@Override
			public void handle(MouseEvent me) {
				// com.neuronrobotics.sdk.common.Log.error("Bowler 3d start " + name);
				mousePosX = me.getSceneX();
				mousePosY = me.getSceneY();
				mouseOldX = me.getSceneX();
				mouseOldY = me.getSceneY();
				orbitLastDragNs = System.nanoTime();
				orbitVelocityX = 0.0;
				orbitVelocityY = 0.0;
				if (me.isPrimaryButtonDown())
					captureMouse = true;
				else
					captureMouse = false;
				resetMouseTime();
				movingActive = true;
			}
		});
		addMouseFilter(scene, MouseEvent.MOUSE_RELEASED, new EventHandler<MouseEvent>() {
			@Override
			public void handle(MouseEvent me) {
				movingActive = false;
				orbitLastDragNs = 0L;
				orbitVelocityX = 0.0;
				orbitVelocityY = 0.0;
			}
		});
		addMouseFilter(scene, MouseEvent.MOUSE_DRAGGED, new EventHandler<MouseEvent>() {

			@Override
			public void handle(MouseEvent me) {
				resetMouseTime();

				Node node = (Node) me.getSource();
				double mouseY = me.getY(); // Y position relative to the node itself
				double nodeHeight = node.getBoundsInLocal().getHeight();
				aboveSplit = mouseY < (nodeHeight / 2);

				mouseOldX = mousePosX;
				mouseOldY = mousePosY;
				mousePosX = me.getSceneX();
				mousePosY = me.getSceneY();
				mouseDeltaX = (mousePosX - mouseOldX);
				mouseDeltaY = (mousePosY - mouseOldY);
				double modifier = 1.0;
				double modifierFactor = 0.1;

				if (getControlsMap().isSlowMove(me))
					modifier = 0.1;

				if (getControlsMap().isRotate(me)) {
					double orbitFactor = modifierFactor * mouseScale;
					if (adaptiveOrbitEnabled)
						orbitFactor = calculateAdaptiveOrbitFactor();
					double el = getVirtualcam().getTiltAngle();
					boolean above = (el > 0);
					// if (aboveSplit) {
					// above=!above;
					// }
					// System.out.println("Above = "+el);
					double i = above ? -1 : 1;
					TransformNR trans = new TransformNR(0, 0, 0, new RotationNR(mouseDeltaY * modifier * orbitFactor,
							i * mouseDeltaX * modifier * orbitFactor, 0));

					moveCamera(trans);
				}

				if (getControlsMap().isMove(me) && move) {
					double depth = -100 / getVirtualcam().getZoomDepth();

					// Limit smallest movement amount
					depth = Math.min(100, depth);
					TransformNR newPose = new TransformNR(
							mouseDeltaX * modifierFactor * modifier * (mouseScale / 2) / depth,
							mouseDeltaY * modifierFactor * modifier * (mouseScale / 2) / depth, 0, new RotationNR());
					moveCamera(newPose);
				}
			}
		});

		addScrollFilter(scene, ScrollEvent.ANY, t -> {
			if (getControlsMap().isZoom(t)) {
				double deltaY = t.getDeltaY();
				zoomIncrement(deltaY);
			}
			t.consume();
		});

	}

	/*
	 * DEVELOPMENT --add-exports javafx.graphics/com.sun.javafx.scene=ALL-UNNAMED
	 * --add-exports javafx.graphics/com.sun.javafx.geom=ALL-UNNAMED --add-exports
	 * javafx.graphics/com.sun.javafx.scene.input=ALL-UNNAMED --add-exports
	 * javafx.graphics/com.sun.javafx.geom.transform=ALL-UNNAMED public double
	 * objectDistance() {
	 *
	 * Point3D p = camera.localToScene(0, 0, 0); Vec3d camPos = new Vec3d(-p.getX(),
	 * p.getY(), -p.getZ());
	 *
	 * Point3D dir = camera.localToScene(0, 0, -1).subtract(camera.localToScene(0,
	 * 0, 0)).normalize(); Vec3d camDir = new Vec3d(dir.getX(), -dir.getY(),
	 * dir.getZ());
	 *
	 * //System.out.println("\nCamera position : " + camPos); //System.out.println(
	 * "Camera direction: " + camDir);
	 *
	 * PickRay ray = new PickRay(camPos, camDir, 0.1, 499);
	 *
	 * PickResultChooser chooser = new PickResultChooser();
	 * NodeHelper.pickNode(userGroup, ray, chooser);
	 *
	 * PickResult pr = chooser.toPickResult();
	 *
	 * if ((pr != null) && (pr.getIntersectedNode() != null)) { double dist =
	 * pr.getIntersectedDistance();
	 *
	 * //System.out.println(">>> HIT POINT: " + pr.getIntersectedPoint() +
	 * " Distance: " + (int)dist);
	 *
	 * return dist; }
	 *
	 * return Double.POSITIVE_INFINITY; }
	 */

	public double getCamDistanceToClosestObject() {

		Point3D camPos = camera.localToScene(0, 0, 0);

		// Adjust for camera rotation
		camPos = new Point3D(-camPos.getX(), camPos.getY(), -camPos.getZ());
		Point3D camDir = camera.localToScene(0, 0, -1).subtract(camera.localToScene(0, 0, 0)).normalize();
		camDir = new Point3D(camDir.getX(), -camDir.getY(), camDir.getZ());

		int counter = 0;
		double minDist = Double.MAX_VALUE;
		Point3D closestPoint = new Point3D(0, 0, 0);

		List<Node> children = userGroup.getChildren();
		for (int i = SKIP_USERGROUP_NODES; i < children.size(); i++) {

			Node node = children.get(i);

			// Find closest point to camera on bounding box
			Bounds b = node.getBoundsInParent();
			double closestX = Math.max(b.getMinX(), Math.min(camPos.getX(), b.getMaxX()));
			double closestY = Math.max(b.getMinY(), Math.min(camPos.getY(), b.getMaxY()));
			double closestZ = Math.max(b.getMinZ(), Math.min(camPos.getZ(), b.getMaxZ()));

			Point3D boxPoint = new Point3D(closestX, closestY, closestZ);

			// Direction from camera to closest point on box
			Point3D toObject = boxPoint.subtract(camPos);
			double distToPoint = toObject.magnitude();

			// Inside object - skip FOV check
			if (distToPoint < 0.001) {
				if (distToPoint < minDist) {
					minDist = 0;
					closestPoint = boxPoint;
				}
				continue;
			}

			// Skip objects behind the camera (negative dot product)
			double dot = camDir.dotProduct(toObject);
			if (dot <= 0)
				continue;

			// Check FOV with dot product, 60dg FOV, cos(30)
			double cosAngle = dot / toObject.magnitude();
			if (cosAngle < Math.cos(Math.toRadians(30)))
				continue;

			if (distToPoint < minDist) {
				minDist = distToPoint;
				closestPoint = boxPoint;
			}
		}

		return Math.max(2, minDist);
	}

	public void zoomIncrement(double deltaY) {
		double zoomFactor = -deltaY * getVirtualcam().getZoomDepth() / 500;

		getVirtualcam().setZoomDepth(getVirtualcam().getZoomDepth() + zoomFactor);

	}

	/** Install a world-space tracking layer before focus and user camera transforms; call on FX. */
	public void setCameraTrackingTransform(Transform transform) {
		cameraTrackingGroup.getTransforms().setAll(java.util.Objects.requireNonNull(transform, "transform"));
	}

	public void clearCameraTrackingTransform() {
		cameraTrackingGroup.getTransforms().clear();
	}

	/** Convert a world focus point to the user translation frame; call on FX. */
	public TransformNR worldFocusToUserFrame(Point3D worldPoint) {
		if (!javafx.application.Platform.isFxApplicationThread())
			throw new IllegalStateException("World focus conversion requires the FX thread");
		java.util.Objects.requireNonNull(worldPoint, "worldPoint");
		try {
			// Exclude user orientation and zoom; include tracking, outer focus, and camera offset.
			Transform parent = cameraTrackingGroup.getLocalToParentTransform()
					.createConcatenation(cameraGroup.getLocalToParentTransform())
					.createConcatenation(getFlyingCamera().getCameraFrame().getLocalToParentTransform());
			Point3D local = parent.inverseTransform(worldPoint);
			return new TransformNR(local.getX(), local.getY(), local.getZ());
		} catch (NonInvertibleTransformException e) {
			throw new IllegalStateException("Camera focus frame is not invertible", e);
		}
	}

	public void moveCamera(TransformNR newPose) {
		getFlyingCamera().DriveArc(newPose);
	}

	private void selectObjectsSourceFile(CSG source) {
		new Thread(() -> {
			// this code is thread safed
			BowlerStudioController.getBowlerStudio().clearHighlits();
			debuggerList.clear();
			debuggerIndex = 0;

			for (String ex : source.getCreationEventStackTraceList()) {
				// Thread safed
				String fileName = getFilenameFromTrace(ex);
				int linNum = getLineNumbereFromTrace(ex);

				boolean duplicate = false;
				for (String have : debuggerList) {
					if (getFilenameFromTrace(have).contentEquals(fileName) && getLineNumbereFromTrace(have) == linNum)
						duplicate = true;
				}
				if (!duplicate)
					debuggerList.add(0, ex);

				lastFileSelected = fileName;
				lastFileLine = linNum;
				// this code is thread safed
				BowlerStudioController.getBowlerStudio().setHighlight(locateFile(fileName, source), linNum,
						java.awt.Color.PINK);

			}
			debuggerIndex = debuggerList.size() - 1;
		}).start();
		// BowlerStudio.runLater(()->{
		// fwd.disableProperty().set(false);
		// back.disableProperty().set(true);
		// });

	}

	private File locateFile(String fileName, CSG source) {
		File f = csgSourceFile.get(source);
		if (f != null && f.getName().contains(fileName))
			return f;
		return ScriptingEngine.getFileEngineRunByName(fileName);
	}

	// @Override
	// public void start(Stage primaryStage) {
	//
	//
	// }

	/**
	 * Gets the sub scene.
	 *
	 * @return the sub scene
	 */
	private SubScene getSubScene() {
		return scene;
	}

	/**
	 * Sets the sub scene.
	 *
	 * @param scene the new sub scene
	 */
	public void setSubScene(SubScene scene) {
		com.neuronrobotics.sdk.common.Log.debug("Setting UI scene");
		this.scene = scene;
	}

	/**
	 * Gets the root.
	 *
	 * @return the root
	 */
	public Group getRoot() {
		return rootGroup;
	}

	/**
	 * Removes the arm.
	 */
	public void removeArm() {
		world.getChildren().remove(manipulatorGroup);
	}

	public VirtualCameraMobileBase getVirtualcam() {
		return flyingCamera;
	}

	public void setVirtualcam(VirtualCameraMobileBase virtualcam) {
		this.flyingCamera = virtualcam;
	}

	public VirtualCameraMobileBase getFlyingCamera() {
		return flyingCamera;
	}

	public void setFlyingCamera(VirtualCameraMobileBase flyingCamera) {
		this.flyingCamera = flyingCamera;
	}

	// public static TransformNR getOffsetforvisualization() {
	// return offsetForVisualization;
	// }

	public CSG getSelectedCsg() {
		return selectedCsg;
	}

	public void cancelSelection() {
		for (CSG key : getCsgMap().keySet()) {

			BowlerStudio.runLater(() -> getCsgMap().get(key).setMaterial(new PhongMaterial(key.getColor())));
		}

		this.selectedCsg = null;
		// new Exception().printStackTrace();
		focusToAffine(new TransformNR(), new Affine());
		resetMouseTime();
	}

	/**
	 * Select a provided affine that is in a given global pose
	 *
	 * @param startingLocation the starting pose
	 * @param rootListener     what affine to attach to
	 */
	public void setSelected(TransformNR startingLocation, Affine rootListener) {
		focusToAffine(startingLocation, rootListener);
	}

	/**
	 * Select a provided affine that is in a given global pose
	 *
	 * @param startingLocation the starting pose
	 * @param rootListener     what affine to attach to
	 */
	public void setSelected(Affine rootListener) {
		focusToAffine(new TransformNR(), rootListener);
	}

	public void setSelectedCsg(List<CSG> selectedCsg) {
		// com.neuronrobotics.sdk.common.Log.error("Selecting group");
		setSelectedCsg(selectedCsg.get(selectedCsg.size() - 1));
		try {

			for (int in = 0; in < selectedCsg.size() - 1; in++) {
				int i = in;
				MeshView mesh = getCsgMap().get(selectedCsg.get(i));
				if (mesh != null)
					BowlerStudio.runLater(() -> {
						try {
							mesh.setMaterial(new PhongMaterial(Color.GOLD));
						} catch (Exception ex) {
						}
					});
			}
		} catch (java.lang.NullPointerException ex0) {
		} // if a selection is called before the limb is loaded
		resetMouseTime();
	}

	public void setSelectedCsg(CSG scg) {
		setSelectedCsg(scg, false);
	}

	public void setSelectedCsg(CSG scg, boolean justHighlight) {

		if (scg == this.selectedCsg)
			return;

		if (focusing)
			return;

		if (scg == null)
			return;

		this.selectedCsg = scg;

		for (CSG key : getCsgMap().keySet()) {

			BowlerStudio.runLater(() -> {
				try {
					getCsgMap().get(key).setMaterial(new PhongMaterial(key.getColor()));
				} catch (Throwable ex) {
				}
			});
		}

		lastSelectedTime = System.currentTimeMillis();

		BowlerStudio.runLater(() -> {
			try {
				getCsgMap().get(selectedCsg).setMaterial(new PhongMaterial(Color.GOLD));
			} catch (Exception e) {
			}
		});

		if (!justHighlight) {
			double xcenter = selectedCsg.getMaxX() / 2 + selectedCsg.getMinX() / 2;
			double ycenter = selectedCsg.getMaxY() / 2 + selectedCsg.getMinY() / 2;
			double zcenter = selectedCsg.getMaxZ() / 2 + selectedCsg.getMinZ() / 2;

			TransformNR poseToMove = new TransformNR();
			CSG finalCSG = selectedCsg;
			if ((selectedCsg.getMaxX() < 1) || (selectedCsg.getMinX() > -1)) {
				finalCSG = finalCSG.movex(-xcenter);
				poseToMove.translateX(xcenter);
			}

			if ((selectedCsg.getMaxY() < 1) || (selectedCsg.getMinY() > -1)) {
				finalCSG = finalCSG.movey(-ycenter);
				poseToMove.translateY(ycenter);
			}

			if ((selectedCsg.getMaxZ() < 1) || (selectedCsg.getMinZ() > -1)) {
				finalCSG = finalCSG.movez(-zcenter);
				poseToMove.translateZ(zcenter);
			}

			Affine manipulator2;
			try {
				manipulator2 = selectedCsg.hasManipulator() ? selectedCsg.getManipulator() : new Affine();
				focusToAffine(poseToMove, manipulator2);
			} catch (MissingManipulatorException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

		}
		resetMouseTime();
	}

	public void focusTo(TransformNR poseToMove) {
		focusToAffine(poseToMove, new Affine());
	}

	public void focusToAffine(TransformNR poseToMove, Affine manipulator2) {
		if (focusing)
			return;

		if (manipulator2 == null) {
			com.neuronrobotics.sdk.common.Log.error(new RuntimeException("Can not focus on null affine"));
			return;
		}

		focusing = true;
		BowlerStudio.runLater(() -> {
			Affine centering = TransformFactory.nrToAffine(poseToMove);
			// this section keeps the camera oriented the same way to avoid whipping
			// around

			TransformNR rotationOnlyCOmponentOfManipulator = TransformFactory.affineToNr(manipulator2);
			rotationOnlyCOmponentOfManipulator.setX(0);
			rotationOnlyCOmponentOfManipulator.setY(0);
			rotationOnlyCOmponentOfManipulator.setZ(0);
			TransformNR reverseRotation = rotationOnlyCOmponentOfManipulator.inverse();
			TransformNR startSelectNr = previousTarget.copy();
			TransformNR targetNR;// =
									// TransformFactory.affineToNr(selectedCsg.getManipulator());
			if ((Math.abs(manipulator2.getTx()) > 0.1) || (Math.abs(manipulator2.getTy()) > 0.1)
					|| (Math.abs(manipulator2.getTz()) > 0.1)) {
				targetNR = TransformFactory.affineToNr(manipulator2);
			} else {
				targetNR = TransformFactory.affineToNr(centering);
			}
			this.poseToMove = targetNR;
			Affine interpolator = new Affine();
			Affine correction = TransformFactory.nrToAffine(reverseRotation);
			interpolator.setTx(startSelectNr.getX() - targetNR.getX());
			interpolator.setTy(startSelectNr.getY() - targetNR.getY());
			interpolator.setTz(startSelectNr.getZ() - targetNR.getZ());
			removeAllFocusTransforms();
			cameraGroup.getTransforms().add(interpolator);
			try {
				if ((Math.abs(manipulator2.getTx()) > 0.1) || (Math.abs(manipulator2.getTy()) > 0.1)
						|| (Math.abs(manipulator2.getTz()) > 0.1)) {
					// BowlerStudio.runLater(() -> {
					cameraGroup.getTransforms().add(manipulator2);
					cameraGroup.getTransforms().add(correction);
					// });

				} else
					// BowlerStudio.runLater(() -> {
					cameraGroup.getTransforms().add(centering);
				// });
			} catch (Exception ex) {

				com.neuronrobotics.sdk.common.Log.error(ex);
			}

			focusInterpolate(startSelectNr, targetNR, NUMBER_OF_INTERPOLATION_STEPS, interpolator);
		});
	}

	public void targetAndFollow(TransformNR poseToMove, Affine manipulator2) {
		this.poseToMove = poseToMove;

		if (focusing)
			return;

		if (manipulator2 == null) {
			com.neuronrobotics.sdk.common.Log.error(new RuntimeException("Can not focus on null affine"));
			return;
		}

		focusing = true;
		BowlerStudio.runLater(() -> {
			Affine referenceFrame = TransformFactory.nrToAffine(poseToMove);
			// this section keeps the camera oriented the same way to avoid whipping around

			TransformNR rotationOnlyCOmponentOfManipulator2 = poseToMove.copy();
			rotationOnlyCOmponentOfManipulator2.setX(0);
			rotationOnlyCOmponentOfManipulator2.setY(0);
			rotationOnlyCOmponentOfManipulator2.setZ(0);
			TransformNR reverseRotation2 = rotationOnlyCOmponentOfManipulator2.inverse();
			Affine correction2 = TransformFactory.nrToAffine(reverseRotation2);

			TransformNR rotationOnlyCOmponentOfManipulator = TransformFactory.affineToNr(manipulator2);
			rotationOnlyCOmponentOfManipulator.setX(0);
			rotationOnlyCOmponentOfManipulator.setY(0);
			rotationOnlyCOmponentOfManipulator.setZ(0);
			TransformNR reverseRotation = rotationOnlyCOmponentOfManipulator.inverse();
			Affine correction = TransformFactory.nrToAffine(reverseRotation);

			TransformNR startSelectNr = previousTarget.copy();
			// =
			// TransformFactory.affineToNr(selectedCsg.getManipulat/or());

			targetNR = poseToMove.times(TransformFactory.affineToNr(manipulator2));

			Affine interpolator = new Affine();
			interpolator.setTx(startSelectNr.getX() - targetNR.getX());
			interpolator.setTy(startSelectNr.getY() - targetNR.getY());
			interpolator.setTz(startSelectNr.getZ() - targetNR.getZ());
			removeAllFocusTransforms();
			cameraGroup.getTransforms().add(interpolator);
			cameraGroup.getTransforms().add(referenceFrame);
			try {
				cameraGroup.getTransforms().add(manipulator2);
				cameraGroup.getTransforms().add(correction);
				cameraGroup.getTransforms().add(correction2);
			} catch (Exception ex) {
				com.neuronrobotics.sdk.common.Log.error(ex);
			}
			focusInterpolate(startSelectNr, targetNR, NUMBER_OF_INTERPOLATION_STEPS, interpolator);
		});
	}

	private void resetMouseTime() {
		// com.neuronrobotics.sdk.common.Log.error("Resetting mouse");
		this.lastMosueMovementTime = System.currentTimeMillis();
	}

	double bound180(double in) {
		while (in > 180)
			in -= 360;
		while (in < -180)
			in += 360;
		return in;
	}

	public void focusOrientation(TransformNR orient) {
		focusOrientation(orient, null, getFlyingCamera().getDefaultZoomDepth());
	}

	public Optional<Thread> focusOrientation(TransformNR orient, TransformNR trans, double zoom) {

		abortFocus = true;

		if ((orient != null) || (trans != null)) {

			// Wait until possible previous focus aborts
			Thread thread = new Thread(() -> {
				while (focusing) {
					try {
						Thread.sleep(8);
					} catch (InterruptedException e) {
						focusing = false;
					}
				}

				focusing = true;
				abortFocus = false;
				runSyncFocus(orient, trans, zoom);
			});
			thread.start();
			return Optional.of(thread);
		}
		return Optional.empty();
	}

	private void runSyncFocus(TransformNR orient, TransformNR trans, double zoom) {

		double az = (orient == null)
				? 0
				: bound180(getFlyingCamera().getPanAngle() - 90
						+ Math.toDegrees(orient.getRotation().getRotationAzimuthRadians()));

		double el = (orient == null)
				? 0
				: bound180(getFlyingCamera().getTiltAngle() + 90
						+ Math.toDegrees(orient.getRotation().getRotationElevationRadians()));
		// com.neuronrobotics.sdk.common.Log.error("Focus from\n\taz:" + az + " \n\tel:"
		// + el);
		double x = 0;
		double y = 0;
		double z = 0;
		double zoomDelta = zoom - getFlyingCamera().getZoomDepth();

		if (trans != null) {
			x = trans.getX() - getFlyingCamera().getGlobalX();
			y = trans.getY() - getFlyingCamera().getGlobalY();
			z = trans.getZ() - getFlyingCamera().getGlobalZ();
		}

		int interpolationSteps = Math.max((int) (Math.abs(x) / 6), (int) (Math.abs(y) / 6));
		interpolationSteps = Math.max((int) (Math.abs(z) / 6), interpolationSteps);
		interpolationSteps = Math.max((int) (Math.abs(el) / 5), interpolationSteps);
		interpolationSteps = Math.max((int) (Math.abs(az) / 5), interpolationSteps);
		if (!getFlyingCamera().isZoomLocked())
			interpolationSteps = Math.max((int) (Math.abs(zoomDelta) / 10), interpolationSteps);

		interpolationSteps = Math.min(interpolationSteps, NUMBER_OF_INTERPOLATION_STEPS);
		final int steps = interpolationSteps;

		try {
			for (int i = 0; (i < steps) && !abortFocus; i++) {
				// com.neuronrobotics.sdk.common.Log.error("\tFocus to \n\t\taz:" + aztmp + "
				// \n\t\tel:" + eltmp);
				double mx = x / steps;
				double my = y / steps;
				double mz = z / steps;

				waitingForCompletion = true;
				long startTime = System.currentTimeMillis();

				BowlerStudio.runLater(() -> {
					moveCamera(new TransformNR(0, 0, 0, new RotationNR(-el / steps, -az / steps, 0)));

					getFlyingCamera().DrivePositionAbsolute(mx, my, mz);

					if (!getFlyingCamera().isZoomLocked())
						getFlyingCamera().setZoomDepth(getFlyingCamera().getZoomDepth() + (zoomDelta / steps));
					waitingForCompletion = false;
				});

				// Wait for 36ms including the processing of the update
				while (waitingForCompletion || ((System.currentTimeMillis() - startTime) < 36) && !abortFocus) {
					try {
						Thread.sleep(6);
					} catch (InterruptedException e) {
						abortFocus = true;
					}
				}

			}

			if (!abortFocus) {
				BowlerStudio.runLater(() -> {
					getFlyingCamera().SetOrientation(orient);
					getFlyingCamera().SetPosition(trans);
				});
			}

		} catch (Throwable t) {
			com.neuronrobotics.sdk.common.Log.error(t);
		}

		focusing = false;
		abortFocus = false;
	}

	private void focusInterpolate(TransformNR start, TransformNR target, int interpolationSteps, Affine interpolator) {

		new Thread(() -> {
			int depth = 0;
			while (focusing) {
				try {
					Thread.sleep(16);
				} catch (InterruptedException e) {
					// Auto-generated catch block
					com.neuronrobotics.sdk.common.Log.error(e);
					focusing = false;
				}
				double depthScale = 1 - (double) depth / (double) interpolationSteps;
				double sinunsoidalScale = Math.sin(depthScale * (Math.PI / 2));

				// double xIncrement =target.getX()- ((start.getX() - target.getX()) *
				// depthScale) + start.getX();
				double difference = start.getX() - target.getX();
				double scaledDifference = (difference * sinunsoidalScale);

				double xIncrement = scaledDifference;
				double yIncrement = ((start.getY() - target.getY()) * sinunsoidalScale);
				double zIncrement = ((start.getZ() - target.getZ()) * sinunsoidalScale);

				BowlerStudio.runLater(() -> {
					interpolator.setTx(xIncrement);
					interpolator.setTy(yIncrement);
					interpolator.setTz(zIncrement);
				});
				// com.neuronrobotics.sdk.common.Log.error("Interpolation step " + depth + " x "
				// + xIncrement
				// + " y " + yIncrement + " z " + zIncrement);
				if (depth >= interpolationSteps) {
					// com.neuronrobotics.sdk.common.Log.error("Camera intrpolation done");
					BowlerStudio.runLater(() -> {
						cameraGroup.getTransforms().remove(interpolator);
					});
					previousTarget = target.copy();
					previousTarget.setRotation(new RotationNR());
					focusing = false;
				}

				depth++;
			}
		}).start();

	}

	private void removeAllFocusTransforms() {
		cameraGroup.getTransforms().clear();
	}

	public HashMap<CSG, MeshView> getCsgMap() {
		return csgMap;
	}

	public void setCsgMap(HashMap<CSG, MeshView> csgMap) {
		this.csgMap = csgMap;
	}

	public void setSelectedCsg(File script, int lineNumber) {

		ArrayList<CSG> objsFromScriptLine = new ArrayList<>();
		// check all visable CSGs
		for (CSG checker : getCsgMap().keySet()) {
			for (String trace : checker.getCreationEventStackTraceList()) {
				String[] traceParts = trace.split(":");
				if (traceParts[0].trim().toLowerCase().contains(script.getName().toLowerCase().trim())) {
					// com.neuronrobotics.sdk.common.Log.error("Script matches");
					try {
						int num = Integer.parseInt(traceParts[1].trim());

						if (num == lineNumber) {
							// com.neuronrobotics.sdk.common.Log.error("MATCH");
							objsFromScriptLine.add(checker);
						}
					} catch (Exception e) {
						com.neuronrobotics.sdk.common.Log.error(e);
					}
				}
			}
		}
		if (objsFromScriptLine.size() > 0) {

			setSelectedCsg(objsFromScriptLine);
		}
	}

	public long getLastMosueMovementTime() {
		return lastMosueMovementTime;
	}

	/**
	 * @return the defaultStlDir
	 */
	public File getDefaultStlDir() {
		if (defaultStlDir == null)
			defaultStlDir = new File(System.getProperty("user.home") + "/bowler-workspace/STL/");
		if (!defaultStlDir.exists()) {
			defaultStlDir.mkdirs();
		}

		return defaultStlDir;
	}

	/**
	 * @param defaultStlDir the defaultStlDir to set
	 */
	public void setDefaultStlDir(File defaultStlDir) {
		this.defaultStlDir = defaultStlDir;
	}

	public void focusToAffine(Affine af) {
		focusToAffine(new TransformNR(), af);
	}

	public TransformNR getTargetNR() {
		// Auto-generated method stub
		return poseToMove;
	}

	// /**
	// * The main() method is ignored in correctly deployed JavaFX application.
	// main()
	// * serves only as fallback in case the application can not be launched through
	// * deployment artifacts, e.g., in IDEs with limited FX support. NetBeans
	// ignores
	// * main().
	// *
	// * @param args the command line arguments
	// */
	// public static void main(String[] args) {
	// JavaFXInitializer.go();
	// System.setProperty("prism.dirtyopts", "false");
	//
	// AnchorPane view3d = new AnchorPane();
	// BowlerStudio3dEngine engine = new BowlerStudio3dEngine("Test");
	// engine.rebuild(true);
	// engine.setFocusTraversable(true);
	//
	// engine.addTo(view3d);
	// engine.bind(view3d);
	// engine.handleMouse(view3d);
	//
	// BowlerKernel.runLater(() -> {
	// Stage newStage = new Stage();
	// Scene scene = new Scene(view3d, 1024, 960, true);
	// newStage.setScene(scene);
	// scene.getRoot().setStyle("-fx-font-family: 'Arial';");
	// scene.getRoot().applyCss();
	// scene.getRoot().layout();
	// // Add a close request handler
	// newStage.setOnCloseRequest(event -> {
	// // Exit the JVM when the window is closed
	// System.exit(0);
	// });
	// newStage.show();
	// });
	// }

	public IControlsMap getControlsMap() {
		if (map == null) {
			map = new IControlsMap() {
				long lastClickedTimeLocal = 0;
				long offset = 500;

				public boolean timeToCancel(MouseEvent event) {
					long lastClickedDifference = (System.currentTimeMillis() - lastClickedTimeLocal);
					long differenceIntime = System.currentTimeMillis() - lastSelectedTime;
					boolean ret = false;
					if (differenceIntime > 2000) {
						// reset only if an object is not being selected
						if (lastClickedDifference < offset) {

							com.neuronrobotics.sdk.common.Log.debug("Cancel event detected");
							ret = true;
						}
					}
					lastClickedTimeLocal = System.currentTimeMillis();
					return ret;
				}

				public boolean isSlowMove(MouseEvent event) {
					return Manipulation.isControlOrCommandPressed(event);
				}

				public boolean isRotate(MouseEvent me) {
					boolean shiftDown = me.isShiftDown();
					boolean primaryButtonDown = me.isPrimaryButtonDown();

					return (me.isPrimaryButtonDown() && primaryButtonDown && !shiftDown);
				}

				public boolean isMove(MouseEvent me) {
					boolean shiftDown = me.isShiftDown();
					boolean primaryButtonDown = me.isPrimaryButtonDown();
					boolean secondaryButtonDown = me.isSecondaryButtonDown();
					return (secondaryButtonDown || (primaryButtonDown && shiftDown));
				}

				public boolean isZoom(javafx.scene.input.ScrollEvent t) {
					return ScrollEvent.SCROLL == t.getEventType();
				}

			};
		}
		return map;
	}

	public void setControlsMap(IControlsMap map) {
		this.map = map;
	}

	public void setZoom(int i) {
		flyingCamera.setZoomDepth(i);
	}

	public void setMouseScale(double mouseScale) {
		this.mouseScale = mouseScale;
	}

	/** Enable speed-dependent orbit sensitivity for this viewport only. */
	public void setAdaptiveOrbitEnabled(boolean enabled) {
		adaptiveOrbitEnabled = enabled;
	}

	public void lockZoom() {
		getFlyingCamera().lockZoom();
	}

	@Override
	public void onChange(VirtualCameraMobileBase camera) {
		for (ICameraChangeListener c : listeners) {
			try {
				c.onChange(camera);
			} catch (Throwable t) {
				com.neuronrobotics.sdk.common.Log.error(t);
			}
		}
	}

	public void lockMove() {
		move = false;
		getFlyingCamera().lockMove();
	}

	public void disableControls() {
		// Auto-generated method stub
		disabeControl = true;
	}

	public void placeGrid(TransformNR workplane) {
		BowlerKernel.runLater(() -> {
			TransformFactory.nrToAffine(workplane, gridPlacementAffine);
		});
	}

	@Override
	public void setAllCSG(Collection<CSG> toAdd, File source) {
		clearUserNode();
		addCSG(toAdd, source);
	}

	@Override
	public void addCSG(Collection<CSG> toAdd, File source) {
		for (CSG c : toAdd)
			addObject(c, source);
	}

	@Override
	public void highlightException(File fileEngineRunByName, Throwable ex) {

	}

	@Override
	public Set<CSG> getVisibleCSGs() {
		return getCsgMap().keySet();
	}

	@Override
	public void setSelectedCsg(Collection<CSG> selectedCsg) {
		for (CSG c : selectedCsg)
			selectObjectsSourceFile(c);
	}

	public Affine getRulerOffset() {
		return rulerOffset;
	}

	public void setRulerOffset(Affine rulerOffset) {
		this.rulerOffset = rulerOffset;
	}

	public Affine getRulerInWorkplaneOffset() {
		return rulerInWorkplaneOffset;
	}

	public void setRulerInWorkplaneOffset(Affine rulerInWorkplaneOffset) {
		this.rulerInWorkplaneOffset = rulerInWorkplaneOffset;
	}

	public Group getRulerGroup() {
		return rulerGroup;
	}

	public void setFocusTraversable(boolean b) {
		// if (!b)
		// Log.error(new Exception("Make Scene Non Traversable " + b));
		getSubScene().setFocusTraversable(b);
	}

	public void addTo(AnchorPane view3d) {
		view3d.getChildren().add(getSubScene());
		// anchor it
		AnchorPane.setTopAnchor(getSubScene(), 0.0);
		AnchorPane.setRightAnchor(getSubScene(), 0.0);
		AnchorPane.setLeftAnchor(getSubScene(), 0.0);
		AnchorPane.setBottomAnchor(getSubScene(), 0.0);
		// keep the container so reattachMouseHandlers() can put the camera controls
		// on it as well; see that method for why both nodes are needed
		mouseHost = view3d;
	}

	public Stage getWindow() {
		return (Stage) getSubScene().getScene().getWindow();
	}

	public void setOnDragOver(EventHandler<? super DragEvent> object) {
		getSubScene().setOnDragOver(object);
	}

	public void setOnDragDropped(EventHandler<? super DragEvent> object) {
		getSubScene().setOnDragDropped(object);
	}

	public void setHeight(double doubleValue) {
		getSubScene().setHeight(doubleValue);
	}

	public void setWidth(double doubleValue) {
		getSubScene().setWidth(doubleValue);
	}

	public boolean isSubScene(Object gestureSource) {
		return gestureSource == getSubScene();
	}

	public double getWidth() {
		return getSubScene().getWidth();
	}

	public double getHeight() {
		return getSubScene().getHeight();
	}

	public void bind(AnchorPane viewContainer) {
		getSubScene().widthProperty().bind(viewContainer.widthProperty());
		getSubScene().heightProperty().bind(viewContainer.heightProperty());
	}

	public void addMouseFilter(EventType<MouseEvent> mouseDragged, EventHandler<? super MouseEvent> eventFilter) {
		getSubScene().addEventFilter(mouseDragged, eventFilter);
	}

	public void addKeyFilter(EventType<KeyEvent> mouseDragged, EventHandler<? super KeyEvent> eventFilter) {
		getSubScene().addEventFilter(mouseDragged, eventFilter);
	}

	public void requestFocus() {
		getSubScene().requestFocus();
	}

	public boolean isOrthographicMode() {
		return orthographicMode;
	}

	public void setOrthographicMode(boolean orthographicMode) {
		this.orthographicMode = orthographicMode;
		if (orthographicMode) {
			camera.setFieldOfView(OrthFOV);
		} else {
			camera.setFieldOfView(fieldOfViewDefualt);
		}
		getFlyingCamera().setZoomScale(getOrthographicScale());
		getFlyingCamera()
				.setProjectionMode(orthographicMode ? ProjectionMode.ORTHOGRAPHIC : ProjectionMode.PERSPECTIVE);
	}

	private double getOrthographicScale() {
		return fieldOfViewDefualt / OrthFOV;
	}

	public double getFov() {
		return getFlyingCamera().getFov();
	}

	public static Color getLightGrid() {
		return lightGrid;
	}

	public static void setLightGrid(Color lightGrid) {
		BowlerStudio3dEngine.lightGrid = lightGrid;
	}

	public static Color getGridColor() {
		return gridColor;
	}

	public static void setGridColor(Color gridColor) {
		BowlerStudio3dEngine.gridColor = gridColor;
	}

	public static Color getGridKey() {
		return gridKey;
	}

	public static void setGridKey(Color gridKey) {
		BowlerStudio3dEngine.gridKey = gridKey;
	}

	public void setIncrement(double snapGridValue) {
		if (workplaneGroup != null) {
			workplaneGroup.setSnap(snapGridValue);
		}
	}

	public void hideGridLines() {
		if (workplaneGroup != null) {
			workplaneGroup.hideLines();
		}
	}

	public void showGridLines() {
		if (workplaneGroup != null) {
			workplaneGroup.showLines();
		}
	}

	public boolean isMoving(long since) {
		long l = System.currentTimeMillis() - lastMosueMovementTime;
		if (l < since) {
			// Log.debug("Camera moving " + l);
			return true;
		}
		if (movingActive) {
			// Log.debug("Camera active");
			return true;
		}
		return false;
	}

}

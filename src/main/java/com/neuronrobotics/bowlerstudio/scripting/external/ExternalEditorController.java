package com.neuronrobotics.bowlerstudio.scripting.external;

import java.io.File;
import java.util.ArrayList;

import com.neuronrobotics.bowlerstudio.assets.AssetFactory;
import com.neuronrobotics.bowlerstudio.assets.FontSizeManager;
import com.neuronrobotics.bowlerstudio.scripting.IExternalEditor;
import com.neuronrobotics.bowlerstudio.scripting.ScriptingEngine;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

public class ExternalEditorController {
	private File currentFile;
	boolean hasEditor = false;
	private Button advanced = new Button();
	private ImageView image = new ImageView();
	private ArrayList<IExternalEditor> editors = new ArrayList<IExternalEditor>();

	private void loadEditors() {
		editors.add(new SVGExternalEditor());
		editors.add(new GroovyEclipseExternalEditor());
		editors.add(new ThonnyExternalEditor());
		editors.add(new ArduinoExternalEditor());
		editors.add(new BlenderExternalEditor());
		editors.add(new FreeCADExternalEditor());
		editors.add(new SceneBuilderExternalEditor());
		editors.add(new OpenSCADExternalEditor());
		editors.add(new CaDoodleExternalEditor());
	}
	private IExternalEditor myEditor = null;
	public ExternalEditorController(File f, CheckBox autoRun, Runnable OnComplete) {
		loadEditors();
		advanced.getStyleClass().add("image-button-highlight");
		this.currentFile = f;
		for (IExternalEditor e : editors) {
			if (e.isSupportedByExtension(f)) {
				hasEditor = true;
				myEditor = e;
				image.setImage(e.getImage());
				FontSizeManager.addListener(fontNum -> {
					image.setScaleX(FontSizeManager.getImageScale());
					image.setScaleY(FontSizeManager.getImageScale());
				});
				com.neuronrobotics.sdk.common.Log
						.debug("ExternalEditorController: FOUND " + f.getName() + " is supported by " + e.getClass());
				break;
			} else {
				// com.neuronrobotics.sdk.common.Log.debug(":ExternalEditorController:
				// "+f.getName()+" is not supported by "+e.getClass());
			}

		}
		if (hasEditor) {

			advanced.setGraphic(image);
			advanced.setTooltip(new Tooltip(
					"Click here to launch " + myEditor.nameOfEditor() + " the advanced editor for this file"));
			advanced.setText(myEditor.nameOfEditor());
			advanced.setMinWidth(100);
			advanced.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
			advanced.setOnAction(event -> {
				advanced.setDisable(true);
				myEditor.launch(currentFile, advanced, OnComplete);
				// autoRun.setSelected(true);
			});
			// FontSizeManager.addListener(fontNum->{
			// advanced.setScaleX(FontSizeManager.getImageScale());
			// advanced.setScaleY(FontSizeManager.getImageScale());
			// });
		} else {
			try {
				Image loadAsset = AssetFactory
						.loadAsset("Script-Tab-" + ScriptingEngine.getShellType(currentFile.getName()) + ".png");
				image.setImage(loadAsset);
				FontSizeManager.addListener(fontNum -> {
					image.setScaleX(FontSizeManager.getImageScale());
					image.setScaleY(FontSizeManager.getImageScale());
				});
			} catch (Exception e) {
				// Auto-generated catch block
				e.printStackTrace();
			}
		}
		image.setFitHeight(30);
		image.setFitWidth(30);

	}

	public Node getControl() {
		if (hasEditor)
			return advanced;
		else
			return image;
	}

}

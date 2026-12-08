package com.example.tablear;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.ar.core.Anchor;
import com.google.ar.core.Frame;
import com.google.ar.core.HitResult;
import com.google.ar.core.Plane;
import com.google.ar.core.TrackingState;
import com.google.ar.sceneform.AnchorNode;
import com.google.ar.sceneform.Node;
import com.google.ar.sceneform.math.Vector3;
import com.google.ar.sceneform.rendering.Color;
import com.google.ar.sceneform.rendering.MaterialFactory;
import com.google.ar.sceneform.rendering.ModelRenderable;
import com.google.ar.sceneform.rendering.ShapeFactory;
import com.google.ar.sceneform.ux.ArFragment;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final float CUBE_SIZE = 0.12f;
    private static final float SPHERE_RADIUS = 0.055f;

    private ArFragment arFragment;
    private TextView statusText;
    private ModelRenderable cubeRenderable;
    private ModelRenderable sphereRenderable;
    private boolean cubePlaced;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.status_text);
        arFragment = (ArFragment) getSupportFragmentManager().findFragmentById(R.id.ar_fragment);

        createRenderables();
        arFragment.getArSceneView().getScene().addOnUpdateListener(frameTime -> placeInitialCube());
        arFragment.setOnTapArPlaneListener((hitResult, plane, motionEvent) -> {
            if (cubePlaced && sphereRenderable != null && isHorizontalPlaneHit(hitResult)) {
                addModel(hitResult.createAnchor(), sphereRenderable, SPHERE_RADIUS);
                statusText.setText(R.string.sphere_placed);
            }
        });
    }

    private void createRenderables() {
        MaterialFactory.makeOpaqueWithColor(this, new Color(0.08f, 0.45f, 1.0f))
                .thenAccept(material -> cubeRenderable = ShapeFactory.makeCube(
                        new Vector3(CUBE_SIZE, CUBE_SIZE, CUBE_SIZE), Vector3.zero(), material))
                .exceptionally(error -> {
                    showRenderError();
                    return null;
                });

        MaterialFactory.makeOpaqueWithColor(this, new Color(1.0f, 0.32f, 0.08f))
                .thenAccept(material -> sphereRenderable = ShapeFactory.makeSphere(
                        SPHERE_RADIUS, Vector3.zero(), material))
                .exceptionally(error -> {
                    showRenderError();
                    return null;
                });
    }

    private void placeInitialCube() {
        if (cubePlaced || cubeRenderable == null) {
            return;
        }

        Frame frame = arFragment.getArSceneView().getArFrame();
        if (frame == null || frame.getCamera().getTrackingState() != TrackingState.TRACKING) {
            return;
        }

        float centerX = arFragment.getArSceneView().getWidth() / 2.0f;
        float centerY = arFragment.getArSceneView().getHeight() / 2.0f;
        List<HitResult> hits = frame.hitTest(centerX, centerY);

        for (HitResult hit : hits) {
            if (isHorizontalPlaneHit(hit)) {
                addModel(hit.createAnchor(), cubeRenderable, CUBE_SIZE / 2.0f);
                cubePlaced = true;
                statusText.setText(R.string.cube_placed);
                return;
            }
        }
    }

    private boolean isHorizontalPlaneHit(HitResult hit) {
        if (!(hit.getTrackable() instanceof Plane)) {
            return false;
        }
        Plane plane = (Plane) hit.getTrackable();
        return plane.getType() == Plane.Type.HORIZONTAL_UPWARD_FACING
                && plane.getTrackingState() == TrackingState.TRACKING
                && plane.isPoseInPolygon(hit.getHitPose());
    }

    private void addModel(Anchor anchor, ModelRenderable renderable, float height) {
        AnchorNode anchorNode = new AnchorNode(anchor);
        anchorNode.setParent(arFragment.getArSceneView().getScene());

        Node modelNode = new Node();
        modelNode.setParent(anchorNode);
        modelNode.setLocalPosition(new Vector3(0.0f, height, 0.0f));
        modelNode.setRenderable(renderable);
    }

    private void showRenderError() {
        runOnUiThread(() -> Toast.makeText(this, R.string.render_error, Toast.LENGTH_LONG).show());
    }
}

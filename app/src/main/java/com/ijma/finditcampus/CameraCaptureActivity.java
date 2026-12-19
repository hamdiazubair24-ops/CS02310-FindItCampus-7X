package com.ijma.finditcampus;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraCaptureActivity extends BaseActivity {

    private PreviewView previewView;
    private ImageCapture imageCapture;
    private ExecutorService cameraExecutor;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            startCamera();
                        } else {
                            Toast.makeText(this,
                                    "Camera permission is needed to take a photo.",
                                    Toast.LENGTH_LONG).show();
                            finish();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_capture);

        previewView = findViewById(R.id.cameraPreview);
        Button takePhotoButton = findViewById(R.id.buttonCapturePhoto);
        Button cancelButton = findViewById(R.id.buttonCancelCamera);

        cameraExecutor = Executors.newSingleThreadExecutor();

        takePhotoButton.setOnClickListener(view -> takePhoto());
        cancelButton.setOnClickListener(view -> finish());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> providerFuture =
                ProcessCameraProvider.getInstance(this);

        providerFuture.addListener(() -> {
            try {
                ProcessCameraProvider provider = providerFuture.get();

                Preview preview = new Preview.Builder().build();
                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                CameraSelector selector = CameraSelector.DEFAULT_BACK_CAMERA;

                provider.unbindAll();
                provider.bindToLifecycle(
                        this,
                        selector,
                        preview,
                        imageCapture
                );

                preview.setSurfaceProvider(previewView.getSurfaceProvider());

            } catch (Exception exception) {
                Toast.makeText(this,
                        "Could not start the camera. Check that this device has a working camera.",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (imageCapture == null) {
            Toast.makeText(this, "Camera is still starting. Try again in a moment.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        File photoDirectory = new File(getFilesDir(), "item_photos");
        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            Toast.makeText(this, "Could not create the photo folder.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        File photoFile = new File(
                photoDirectory,
                "item_" + System.currentTimeMillis() + ".jpg"
        );

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(
                outputOptions,
                cameraExecutor,
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(
                            ImageCapture.OutputFileResults outputFileResults) {
                        String photoUri = android.net.Uri.fromFile(photoFile).toString();

                        runOnUiThread(() -> {
                            Intent result = new Intent();
                            result.putExtra("captured_photo_uri", photoUri);
                            setResult(RESULT_OK, result);
                            finish();
                        });
                    }

                    @Override
                    public void onError(ImageCaptureException exception) {
                        photoFile.delete();
                        runOnUiThread(() ->
                                Toast.makeText(
                                        CameraCaptureActivity.this,
                                        "Could not take the photo. Please try again.",
                                        Toast.LENGTH_LONG
                                ).show()
                        );
                    }
                }
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
    }
}
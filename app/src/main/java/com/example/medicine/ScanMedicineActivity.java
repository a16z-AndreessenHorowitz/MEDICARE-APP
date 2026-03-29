package com.example.medicine;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.List;
import java.util.concurrent.ExecutionException;

public class ScanMedicineActivity extends AppCompatActivity {
    private PreviewView previewView;
    private TextRecognizer textRecognizer;
    private BarcodeScanner barcodeScanner;

    private boolean isNavigating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_medicine);

        previewView = findViewById(R.id.previewView);
        textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        barcodeScanner = BarcodeScanning.getClient();

        startCamera();
    }

    private void startCamera() {
        var cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new android.util.Size(1280, 720)) // Ép lên HD
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), image -> {
                    processImageProxy(image);
                });

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }
    private String capitalizeFirstLetter(String text) {
        if (text == null || text.isEmpty()) return text;

        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
    @androidx.annotation.OptIn(markerClass = androidx.camera.core.ExperimentalGetImage.class)
    private void processImageProxy(ImageProxy imageProxy) {
        if (isNavigating || imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(
                imageProxy.getImage(),
                imageProxy.getImageInfo().getRotationDegrees()
        );

        Task<List<Barcode>> barcodeTask = barcodeScanner.process(image);
        Task<Text> textTask = textRecognizer.process(image);

        barcodeTask.addOnSuccessListener(barcodes -> {
            for (Barcode barcode : barcodes) {
                String rawValue = barcode.getRawValue();

                if (rawValue != null && !rawValue.isEmpty()) {
                    String medicineName = getMedicineNameFromBarcode(rawValue);

                    if (medicineName != null && !isNavigating) {
                        isNavigating = true;
                        Log.d("BARCODE_SCAN", "Tìm thấy thuốc: " + medicineName);


                        returnResult(medicineName);
                        return;
                    } else if (medicineName == null) {
                        Log.d("BARCODE_SCAN", "Mã lạ chưa có trong Database: " + rawValue);
                    }
                }
            }
        });

        textTask.addOnSuccessListener(visionText -> {
            String allDetectedText = visionText.getText();
            if (!allDetectedText.isEmpty()) {
                Log.d("OCR_SCAN", "Máy đang thấy chữ: " + allDetectedText.replace("\n", " "));
            }

            for (Text.TextBlock block : visionText.getTextBlocks()) {
                for (Text.Line line : block.getLines()) {
                    String rawLine = line.getText();
                    String cleaned = cleanLineText(rawLine);


                    if (cleaned.length() >= 3 && !isNavigating) {


                        if (checkSimilarity(cleaned, "Coldacmin") > 0.7) {
                            isNavigating = true;
                            returnResult("Coldacmin");
                            return;
                        }


                        if (!cleaned.isEmpty() && cleaned.length() > 4) {
                            isNavigating = true;
                            Log.d("OCR_SCAN", "Xác nhận thương hiệu lọt lưới: " + cleaned);

                            returnResult(capitalizeFirstLetter(cleaned));
                            return;
                        }
                    }
                }
            }
        });

        // 3. ĐÓNG KHUNG HÌNH KHI CẢ 2 TÁC VỤ ĐÃ XONG (Tránh lag/treo camera)
        Tasks.whenAllComplete(barcodeTask, textTask).addOnCompleteListener(task -> {
            imageProxy.close();
        });
    }

    private String cleanLineText(String input) {
        String text = input.toLowerCase()
                .replaceAll("[àáạảãâầấậẩẫăằắặẳẵ]", "a")
                .replaceAll("[èéẹẻẽêềếệểễ]", "e")
                .replaceAll("[ìíịỉĩ]", "i")
                .replaceAll("[òóọỏõôồốộổỗơờớợởỡ]", "o")
                .replaceAll("[ùúụủũưừứựửữ]", "u")
                .replaceAll("[ỳýỵỷỹ]", "y")
                .replaceAll("đ", "d")
                .replaceAll("[^a-z0-9\\s]", "").trim();

        String[] blacklist = {"mg", "hsd", "exp", "lot", "dhg", "pharma", "flu", "cam", "sot", "mui"};
        for (String noise : blacklist) {
            if (text.contains(noise)) return "";
        }
        return text;
    }

    private void returnResult(String text) {
        Intent intent = new Intent(this, AddMedicationActivity.class);
        intent.putExtra("scanned_med_name", text);
        startActivity(intent);
        finish();
    }

    private double checkSimilarity(String s1, String s2) {
        String longer = s1.toLowerCase(), shorter = s2.toLowerCase();
        if (s1.length() < s2.length()) {
            longer = s2.toLowerCase();
            shorter = s1.toLowerCase();
        }
        int longerLength = longer.length();
        if (longerLength == 0) return 1.0;
        return (longerLength - editDistance(longer, shorter)) / (double) longerLength;
    }

    private int editDistance(String s1, String s2) {
        int[] costs = new int[s2.length() + 1];
        for (int i = 0; i <= s1.length(); i++) {
            int lastValue = i;
            for (int j = 0; j <= s2.length(); j++) {
                if (i == 0) costs[j] = j;
                else {
                    if (j > 0) {
                        int newValue = costs[j - 1];
                        if (s1.charAt(i - 1) != s2.charAt(j - 1))
                            newValue = Math.min(Math.min(newValue, lastValue), costs[j]) + 1;
                        costs[j - 1] = lastValue;
                        lastValue = newValue;
                    }
                }
            }
            if (i > 0) costs[s2.length()] = lastValue;
        }
        return costs[s2.length()];
    }
    private String getMedicineNameFromBarcode(String barcode) {
        java.util.Map<String, String> barcodeDatabase = new java.util.HashMap<>();

        barcodeDatabase.put("8934563123456", "Coldacmin");
        barcodeDatabase.put("8935048912345", "Paracetamol 500mg");
        barcodeDatabase.put("8931112223334", "Cozz");
        barcodeDatabase.put("5000219020122", "Gold");
        barcodeDatabase.put("362032612805", "Obagi");
        if (barcodeDatabase.containsKey(barcode)) {
            return barcodeDatabase.get(barcode);
        } else {
            return null;
        }
    }
}
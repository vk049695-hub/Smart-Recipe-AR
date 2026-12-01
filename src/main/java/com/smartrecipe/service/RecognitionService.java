package com.smartrecipe.service;

import com.smartrecipe.dto.RecognizeResponseDTO;
import com.smartrecipe.dto.RecognizedItemDTO;
import com.smartrecipe.exception.BadRequestException;
import com.smartrecipe.service.recognition.RecognitionEngine;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RecognitionService {

    private static final String NOTE =
            "This is a simple color-based guess for demonstration, not a trained "
                    + "neural network. Please verify each suggestion and correct it using "
                    + "manual selection.";

    private final RecognitionEngine engine;

    public RecognitionService(RecognitionEngine engine) {
        this.engine = engine;
    }

    public RecognizeResponseDTO recognize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please upload an image file.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new BadRequestException("Unsupported file type. Please upload an image (PNG or JPG).");
        }

        BufferedImage image;
        try {
            image = ImageIO.read(file.getInputStream());
        } catch (IOException e) {
            throw new BadRequestException("Could not read the uploaded image.");
        }
        if (image == null) {
            throw new BadRequestException("Unsupported image format. Please upload a PNG or JPG image.");
        }

        List<RecognizedItemDTO> recognized = engine.recognize(image);
        return new RecognizeResponseDTO(engine.name(), NOTE, recognized);
    }
}

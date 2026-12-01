package com.smartrecipe.controller;

import com.smartrecipe.dto.RecognizeResponseDTO;
import com.smartrecipe.service.RecognitionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ingredients")
public class RecognitionController {

    private final RecognitionService recognitionService;

    public RecognitionController(RecognitionService recognitionService) {
        this.recognitionService = recognitionService;
    }

    @PostMapping("/recognize")
    public ResponseEntity<RecognizeResponseDTO> recognize(
            @RequestParam("image") MultipartFile image) {
        return ResponseEntity.ok(recognitionService.recognize(image));
    }
}

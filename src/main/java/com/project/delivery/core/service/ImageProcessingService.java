package com.project.delivery.core.service;

import com.project.delivery.core.model.ProcessedImage;
import org.springframework.web.multipart.MultipartFile;

public interface ImageProcessingService {

    ProcessedImage process(
            MultipartFile file,
            long maximumSizeBytes
    );
}
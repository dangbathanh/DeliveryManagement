package com.project.order_and_delivery_management.core.service;

import com.project.order_and_delivery_management.core.model.ProcessedImage;
import org.springframework.web.multipart.MultipartFile;

public interface ImageProcessingService {

    ProcessedImage process(
            MultipartFile file,
            long maximumSizeBytes
    );
}
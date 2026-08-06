package com.ecommerce.project.service.impl;

import com.ecommerce.project.service.FileService;
import com.ecommerce.project.service.CloudinaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;


@Service
@RequiredArgsConstructor
public class FileServiceImp implements FileService {
    private final CloudinaryService cloudinaryService;

    @Override
    public String uploadImage(MultipartFile file) throws IOException {
        String imageURL = this.cloudinaryService.upload(file);
        return imageURL;
    }
}

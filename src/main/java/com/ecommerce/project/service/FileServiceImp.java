package com.ecommerce.project.service;

import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@Service
public class FileServiceImp implements FileService {
    @Autowired
    private CloudinaryService  cloudinaryService;
    @Override
    public String uploadImage(MultipartFile file) throws IOException {
        String imageURL = this.cloudinaryService.upload(file);
        return imageURL;
    }
}

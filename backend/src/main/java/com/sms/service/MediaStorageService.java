package com.sms.service;

import org.springframework.web.multipart.MultipartFile;

public interface MediaStorageService {

    String store(MultipartFile file);
}

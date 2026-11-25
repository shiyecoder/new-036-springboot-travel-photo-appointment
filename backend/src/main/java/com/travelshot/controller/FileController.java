package com.travelshot.controller;

import com.travelshot.common.ParamUtil;
import com.travelshot.common.R;
import com.travelshot.service.FileService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 通用上传：前端所有图片字段都走这里，落盘到项目根 uploads/，禁止外链。
 */
@RestController
@RequestMapping("/api/file")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/upload")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                         @RequestParam(value = "bizType", required = false) String bizType) {
        return R.ok(fileService.upload(file, ParamUtil.str(bizType)));
    }
}

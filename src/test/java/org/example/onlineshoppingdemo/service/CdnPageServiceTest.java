package org.example.onlineshoppingdemo.service;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CdnPageServiceTest {
    @Resource
    CdnPageService cdnPageService;

    @BeforeEach
    void setUp() {
    }

    @Test
    void createHtml() {
    }
}
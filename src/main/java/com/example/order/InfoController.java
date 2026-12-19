package com.example.order;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/info：回報目前執行的版本與 Pod 名稱。
 * version 來自建置映像時傳入的 APP_VERSION（CI 中就是 commit SHA），
 * 部署完成後打這支 API，就能確認叢集裡跑的是哪一次提交。
 */
@RestController
public class InfoController {

    private final String version;
    private final String pod;

    public InfoController(@Value("${app.version}") String version,
                          @Value("${HOSTNAME:local}") String pod) {
        this.version = version;
        this.pod = pod;
    }

    @GetMapping("/api/info")
    public Map<String, String> info() {
        return Map.of(
                "service", "order-service",
                "version", version,
                "pod", pod);
    }
}

package com.afrotherapy.road;

import com.afrotherapy.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/road/asks")
public class CityAskAdminController {

    private final CityAskService asks;

    public CityAskAdminController(CityAskService asks) {
        this.asks = asks;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(asks.adminList(), "OK");
    }
}

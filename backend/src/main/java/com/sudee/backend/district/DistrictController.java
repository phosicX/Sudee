package com.sudee.backend.district;

import com.sudee.backend.common.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DistrictController {

    private final DistrictService districtService;

    public DistrictController(DistrictService districtService) {
        this.districtService = districtService;
    }

    @GetMapping("/api/v1/districts")
    public ApiResponse<List<DistrictDto>> list() {
        return ApiResponse.ok(districtService.list());
    }
}

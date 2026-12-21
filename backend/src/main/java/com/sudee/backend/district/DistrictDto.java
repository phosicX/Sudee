package com.sudee.backend.district;

public record DistrictDto(Long id, String name) {

    public static DistrictDto from(District district) {
        return new DistrictDto(district.getId(), district.getName());
    }
}

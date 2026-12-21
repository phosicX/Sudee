package com.sudee.backend.district;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class DistrictService {

    private final DistrictRepository districtRepository;

    public DistrictService(DistrictRepository districtRepository) {
        this.districtRepository = districtRepository;
    }

    public List<DistrictDto> list() {
        return districtRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(DistrictDto::from)
                .toList();
    }
}

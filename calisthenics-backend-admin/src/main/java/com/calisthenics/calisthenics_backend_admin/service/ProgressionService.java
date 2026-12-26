package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.ProgressionDto;
import com.calisthenics.calisthenics_backend_common.entity.Progression;
import com.calisthenics.calisthenics_backend_common.repository.ProgressionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Read-only access to progressions, used by the exercise-progression screens. */
@Service
@RequiredArgsConstructor
public class ProgressionService {

    private final ProgressionRepository progressionRepository;

    @Transactional(readOnly = true)
    public List<ProgressionDto> getProgressions(Progression.Status status) {
        Sort sort = Sort.by("progressionName", "progressionId");
        List<Progression> progressions = status == null
                ? progressionRepository.findAll(sort)
                : progressionRepository.findByStatus(status, sort);
        return progressions.stream().map(ProgressionService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProgressionDto getProgression(Integer id) {
        return progressionRepository.findById(id)
                .map(ProgressionService::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Progression not found"));
    }

    private static ProgressionDto toDto(Progression progression) {
        return ProgressionDto.builder()
                .progressionId(progression.getProgressionId())
                .progressionName(progression.getProgressionName())
                .progressionDescription(progression.getProgressionDescription())
                .completed(progression.getCompleted())
                .status(progression.getStatus())
                .createdAt(progression.getCreatedAt())
                .createdBy(progression.getCreatedBy())
                .modifiedAt(progression.getModifiedAt())
                .modifiedBy(progression.getModifiedBy())
                .build();
    }
}

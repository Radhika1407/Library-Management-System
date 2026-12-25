package com.lms.library_management.dto;

import java.util.List;

public record GenreResponseDTO(Long id, String name, Long parentId, String parentName,
                               List<GenreResponseDTO> children) {
}

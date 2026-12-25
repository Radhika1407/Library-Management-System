package com.lms.library_management.service;

import com.lms.library_management.dto.GenreRequestDTO;
import com.lms.library_management.dto.GenreResponseDTO;
import com.lms.library_management.entity.Genre;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.GenreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class GenreService {

    private final GenreRepository genreRepository;

    public GenreService(GenreRepository genreRepository) {
        this.genreRepository = genreRepository;
    }

    @Transactional
    public GenreResponseDTO create(GenreRequestDTO request) {
        Genre genre = new Genre();
        applyRequest(genre, request);
        return toResponse(genreRepository.save(genre));
    }

    @Transactional(readOnly = true)
    public List<GenreResponseDTO> findAll() {
        return genreRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public GenreResponseDTO update(Long id, GenreRequestDTO request) {
        Genre genre = genreRepository.findById(id)
                .orElseThrow(() -> new CustomException("Genre not found"));
        applyRequest(genre, request);
        return toResponse(genreRepository.save(genre));
    }

    private void applyRequest(Genre genre, GenreRequestDTO request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new CustomException("Genre name is required");
        }

        genre.setName(request.name().trim());
        if (request.parentId() == null) {
            genre.setParent(null);
            return;
        }

        Genre parent = genreRepository.findById(request.parentId())
                .orElseThrow(() -> new CustomException("Parent genre not found"));
        if (genre.getId() != null && genre.getId().equals(parent.getId())) {
            throw new CustomException("A genre cannot be its own parent");
        }

        // Walking upward from the proposed parent detects both direct and indirect cycles.
        Set<Long> visited = new HashSet<>();
        Genre ancestor = parent;
        while (ancestor != null) {
            if (genre.getId() != null && genre.getId().equals(ancestor.getId())) {
                throw new CustomException("Genre hierarchy cannot contain a cycle");
            }
            if (ancestor.getId() != null && !visited.add(ancestor.getId())) {
                throw new CustomException("Existing genre hierarchy contains a cycle");
            }
            ancestor = ancestor.getParent();
        }
        genre.setParent(parent);
    }

    private GenreResponseDTO toResponse(Genre genre) {
        Genre parent = genre.getParent();
        return new GenreResponseDTO(genre.getId(), genre.getName(),
                parent == null ? null : parent.getId(), parent == null ? null : parent.getName(),
                genre.getChildren() == null ? List.of()
                        : genre.getChildren().stream().map(this::toResponse).toList());
    }
}

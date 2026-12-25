package com.lms.library_management.controller;


import com.lms.library_management.dto.GenreRequestDTO;
import com.lms.library_management.dto.GenreResponseDTO;
import com.lms.library_management.service.GenreService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/genres")
public class GenreController {

    private final GenreService genreService;
    public GenreController(GenreService genreService){
        this.genreService=genreService;
    }

    @PostMapping
    public GenreResponseDTO createGenre(@RequestBody GenreRequestDTO request)
    {
        return genreService.create(request);
    }

    @GetMapping
    public List<GenreResponseDTO> getAllGenres()
    {
        return genreService.findAll();
    }

    @PutMapping("/{id}")
    public GenreResponseDTO updateGenre(@PathVariable Long id, @RequestBody GenreRequestDTO request) {
        return genreService.update(id, request);
    }
}

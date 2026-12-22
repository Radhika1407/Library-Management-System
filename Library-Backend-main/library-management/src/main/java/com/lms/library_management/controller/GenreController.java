package com.lms.library_management.controller;


import com.lms.library_management.entity.Genre;
import com.lms.library_management.repository.GenreRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/genres")
public class GenreController {

    private final GenreRepository genreRepository;
    public GenreController(GenreRepository genreRepository){
        this.genreRepository=genreRepository;
    }

    @PostMapping
    public Genre createGenre(@RequestBody Genre genre)
    {
        return genreRepository.save(genre);
    }

    @GetMapping
    public List<Genre> getAllGenres()
    {
        return genreRepository.findAll();
    }
}

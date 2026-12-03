package com.example.lab1.controller;

import com.example.lab1.dto.CosmoCatDto;
import com.example.lab1.dto.KittyProductDto;
import com.example.lab1.service.CosmoCatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cosmo-cats")
public class CosmoCatController {

    private final CosmoCatService cosmoCatService;

    public CosmoCatController(CosmoCatService cosmoCatService) {
        this.cosmoCatService = cosmoCatService;
    }

    @GetMapping
    public List<CosmoCatDto> getCosmoCats() {
        return cosmoCatService.getCosmoCats();
    }

    @GetMapping("/kitty-products")
    public List<KittyProductDto> getKittyProducts() {
        return cosmoCatService.getKittyProducts();
    }
}

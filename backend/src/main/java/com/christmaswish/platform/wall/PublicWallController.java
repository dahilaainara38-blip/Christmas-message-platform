package com.christmaswish.platform.wall;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/walls")
public class PublicWallController {

    private final WallService wallService;

    public PublicWallController(WallService wallService) {
        this.wallService = wallService;
    }

    @GetMapping("/{shareCode}")
    public WallService.PublicWall find(@PathVariable String shareCode) {
        return wallService.publicWall(shareCode);
    }
}

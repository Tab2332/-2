package com.rental.controller;

import com.rental.common.Result;
import com.rental.dto.ChangePasswordDTO;
import com.rental.dto.UpdateProfileDTO;
import com.rental.security.UserContext;
import com.rental.service.ComputerService;
import com.rental.service.UserService;
import com.rental.vo.ComputerVO;
import com.rental.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Validated
public class UserController {

    private final UserService userService;
    private final ComputerService computerService;

    @GetMapping("/profile")
    public Result<UserVO> profile() {
        return Result.ok(userService.getProfile(UserContext.getUserId()));
    }

    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
        return Result.ok("资料已更新", userService.updateProfile(UserContext.getUserId(), dto));
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        userService.changePassword(UserContext.getUserId(), dto);
        return Result.ok("密码修改成功，请重新登录", null);
    }

    @GetMapping("/favorites")
    public Result<List<ComputerVO>> favorites() {
        return Result.ok(computerService.listFavoriteComputers(UserContext.getUserId()));
    }

    @PostMapping("/favorites/{computerId}")
    public Result<Map<String, Boolean>> toggleFavorite(@PathVariable Long computerId) {
        boolean favorited = userService.toggleFavorite(UserContext.getUserId(), computerId);
        return Result.ok(favorited ? "已加入收藏" : "已取消收藏", java.util.Collections.singletonMap("favorited", favorited));
    }
}

package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.MenuVO;
import xyz.kuailemao.service.MenuService;

import java.util.List;

@RestController
@RequestMapping("/menu")
public class MenuController {

    @Resource
    private MenuService menuService;

    /** 原前端用类型 0 请求当前登录用户的路由菜单。 */
    @GetMapping("/router/list/0")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<List<MenuVO>> listCurrentMenus() {
        return menuService.listCurrentMenus();
    }
}

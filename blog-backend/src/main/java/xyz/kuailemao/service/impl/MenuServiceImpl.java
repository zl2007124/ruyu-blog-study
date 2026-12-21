package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Menu;
import xyz.kuailemao.domain.entity.Role;
import xyz.kuailemao.domain.entity.RoleMenu;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.MenuVO;
import xyz.kuailemao.mapper.MenuMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.RoleMenuMapper;
import xyz.kuailemao.service.MenuService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MenuServiceImpl implements MenuService {
    @Resource
    private SecurityUtils securityUtils;

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private RoleMenuMapper roleMenuMapper;

    @Resource
    private MenuMapper menuMapper;


    @Override
    public ResponseResult<List<MenuVO>> listCurrentMenus() {
        Long userId = securityUtils.getCurrentUserId();

        if (userId == null) {
            return ResponseResult.failure("用户未登录");
        }

        List<Role> roles = roleMapper.selectRolesByUserId(userId);
        List<Long> roleIds = new ArrayList<>();

        for (Role role : roles) {
            roleIds.add(role.getId());
        }

        if (roleIds.isEmpty()) {
            return ResponseResult.success(new ArrayList<>());
        }
        QueryWrapper<RoleMenu> roleMenuQuery = new QueryWrapper<>();

        roleMenuQuery.select("menu_id");
        roleMenuQuery.in("role_id", roleIds);
        roleMenuQuery.eq("is_deleted", 0);

        List<RoleMenu> roleMenus = roleMenuMapper.selectList(roleMenuQuery);

        List<Long> menuIds = new ArrayList<>();

        for (RoleMenu roleMenu : roleMenus) {
            menuIds.add(roleMenu.getMenuId());
        }

        if (menuIds.isEmpty()) {
            return ResponseResult.success(new ArrayList<>());
        }

        QueryWrapper<Menu> menuQuery = new QueryWrapper<>();

        menuQuery.in("id", menuIds);
        menuQuery.eq("is_deleted", 0);
        menuQuery.eq("is_disable", 0);

        menuQuery.orderByAsc("order_num");
        menuQuery.orderByAsc("id");

        List<Menu> menus = menuMapper.selectList(menuQuery);

        // 只在本次查询可见的菜单中查找父级。
        Map<Long, Menu> menuMap = new HashMap<>();
        for (Menu menu : menus) {
            menuMap.put(menu.getId(), menu);
        }
        Map<Long, Boolean> validCache = new HashMap<>();
        List<MenuVO> result = new ArrayList<>();
        for (Menu menu : menus) {

            if (hasValidParent(menu, menuMap, validCache)) {
                MenuVO menuVO = new MenuVO();
                menuVO.setId(menu.getId());
                menuVO.setTitle(menu.getTitle());
                menuVO.setIcon(menu.getIcon());
                menuVO.setPath(menu.getPath());
                menuVO.setComponent(menu.getComponent());
                menuVO.setRedirect(menu.getRedirect());
                menuVO.setParentId(menu.getParentId());
                menuVO.setName(menu.getName());
                menuVO.setUrl(menu.getUrl());
                menuVO.setTarget(menu.getTarget());
                menuVO.setOrderNum(menu.getOrderNum());

                menuVO.setAffix(
                        Integer.valueOf(1).equals(menu.getAffix())
                );

                menuVO.setHideInMenu(
                        Integer.valueOf(1).equals(menu.getHideInMenu())
                );

                menuVO.setKeepAlive(
                        Integer.valueOf(1).equals(menu.getKeepAlive())
                );

                result.add(menuVO);
            }
        }

        return ResponseResult.success(result);
    }

    private boolean hasValidParent(Menu menu, Map<Long, Menu> menuMap, Map<Long, Boolean> validCache) {
        Long menuId = menu.getId();
        Boolean cached = validCache.get(menuId);
        if (cached != null) {
            return cached;
        }

        Long parentId = menu.getParentId();
        if (parentId == null || parentId == 0L) {
            validCache.put(menuId, true);
            return true;
        }

        // 先标记为无效，递归中再次遇到自己就说明父级关系成环。
        validCache.put(menuId, false);
        Menu parent = menuMap.get(parentId);
        if (parent == null) {
            return false;
        }

        boolean valid = hasValidParent(parent, menuMap, validCache);
        validCache.put(menuId, valid);
        return valid;
    }
}

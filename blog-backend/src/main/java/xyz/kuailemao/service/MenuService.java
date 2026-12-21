package xyz.kuailemao.service;

import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.MenuVO;

import java.util.List;

public interface MenuService {

    ResponseResult<List<MenuVO>> listCurrentMenus();


}

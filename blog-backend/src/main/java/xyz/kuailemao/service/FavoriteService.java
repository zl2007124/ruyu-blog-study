package xyz.kuailemao.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.FavoriteListVO;

public interface FavoriteService {

    /** 收藏公开文章；重复请求保持收藏，不刷新时间。 */
    ResponseResult<Void> favoriteArticle(Long articleId);

    /** 取消本人收藏，保留记录；重复取消返回成功。 */
    ResponseResult<Void> cancelFavoriteArticle(Long articleId);

    /** 查询本人是否有效收藏了公开文章。 */
    ResponseResult<Boolean> isFavoriteArticle(Long articleId);
/*分页查询收藏*/
    ResponseResult<Page<FavoriteListVO>> listMyFavorites(Integer page,Integer pageSize);

}

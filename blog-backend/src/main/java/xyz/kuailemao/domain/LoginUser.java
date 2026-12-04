package xyz.kuailemao.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import xyz.kuailemao.domain.entity.User;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 登录用户对象（Day 7 实现）。
 *
 * 实现 Spring Security 的 UserDetails 接口，存进 SecurityContext，
 * 这样每次请求都能拿到"当前登录用户 + 他的权限列表"。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements UserDetails {

    private User user;
    /** 权限标识字符串列表，如 ["system:article:add", ...] */
    private List<String> permissions;

    /**
     * 返回权限集合（Security 用它做 hasAuthority/hasRole 判断）
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        //准备列表存放权限对象
        List<GrantedAuthority> authorities = new ArrayList<>();
        if( permissions != null)
        {
            for(String permission : permissions)
            {
                SimpleGrantedAuthority authority = new SimpleGrantedAuthority(permission);
                authorities.add(authority);
            }
        }
        return authorities;
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {

        if (user == null) {
            return false;
        }

        Integer isDisable = user.getIsDisable();

        if (isDisable == null || isDisable != 0) {
            return false;
        }

        Integer isDeleted = user.getIsDeleted();

        if(isDeleted == null || isDeleted != 0) {
            return false;
        }

        return true;
    }
}

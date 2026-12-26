package com.travel.module.auth.security;

import com.travel.module.auth.entity.User;
import org.springframework.security.core.authority.AuthorityUtils;

/** 只从数据库和服务端配置建立身份，不接受请求体传入的用户 ID 或角色。 */
public final class TravelPrincipal extends org.springframework.security.core.userdetails.User {
    private final long accountId;
    private final String role;

    public TravelPrincipal(User account, boolean admin) {
        super(account.getUsername(), account.getPassword(),
                AuthorityUtils.createAuthorityList(admin ? "ROLE_ADMIN" : "ROLE_USER"));
        this.accountId = account.getId();
        this.role = admin ? "ADMIN" : "USER";
    }

    public long accountId() { return accountId; }
    public String role() { return role; }
}

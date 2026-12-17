package com.dhruven.bookstore.dto;

import com.dhruven.bookstore.entity.Role;

public class LoginResponse
{
    private String token;
    private String tokenType = "Bearer";
    private Long id;
    private String name;
    private String email;
    private Role role;

    public LoginResponse()
    {
    }

    public LoginResponse(String token, Long id,
                         String name, String email, Role role)
    {
        this.token = token;
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public String getToken()
    {
        return token;
    }

    public String getTokenType()
    {
        return tokenType;
    }

    public Long getId()
    {
        return id;
    }

    public String getName()
    {
        return name;
    }

    public String getEmail()
    {
        return email;
    }

    public Role getRole()
    {
        return role;
    }
}
package com.example.pennytrack.models;

public class UserProfile {
    public String uid;
    public String name;
    public String email;
    public String gender;
    public int age;
    public String accountName; // used as the "Wallet / Account" in transaction forms

    public UserProfile() {}

    public UserProfile(String uid, String name, String email, String gender, int age, String accountName) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.gender = gender;
        this.age = age;
        this.accountName = accountName;
    }
}

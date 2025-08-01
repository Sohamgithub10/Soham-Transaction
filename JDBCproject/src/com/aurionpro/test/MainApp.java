package com.aurionpro.test;

import java.util.Scanner;

public class MainApp {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        BankingSystem system = new BankingSystem();
        system.start(sc);
        sc.close();
    }
}


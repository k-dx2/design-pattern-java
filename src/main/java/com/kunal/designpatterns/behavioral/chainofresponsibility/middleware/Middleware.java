package com.kunal.designpatterns.behavioral.chainofresponsibility.middleware;

import java.net.PasswordAuthentication;

/**
 * Base middleware class
 */
public abstract class Middleware {
    private Middleware next;


    public static Middleware link(Middleware first, Middleware... chain) {
        Middleware head = first;
        for (Middleware nextInChain : chain) {
            head.next = nextInChain;
            head = nextInChain;
        }
        return first;

    }
    /**
     * Subclass will implement this method with concrete checks
     */
    public abstract boolean check(String email, String password);

    /**
     * Runs check on the next object in chain or ends traversing if we're in the last object
     */
    protected boolean checkNext(String email, String password)
    {
        if(next==null)
            return true;

        return next.check(email,password);

    }

}

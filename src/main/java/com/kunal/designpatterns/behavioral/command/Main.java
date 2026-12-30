package com.kunal.designpatterns.behavioral.command;

import com.kunal.designpatterns.behavioral.command.editor.Editor;
import com.kunal.designpatterns.creational.abstractfactory.buttons.WinButton;

public class Main {
    public static void main(String[] args)
    {
        Editor editor=new Editor();
        editor.init();
    }
}

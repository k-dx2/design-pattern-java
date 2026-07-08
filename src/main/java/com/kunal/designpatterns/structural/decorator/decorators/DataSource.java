package com.kunal.designpatterns.structural.decorator.decorators;

public interface DataSource {

    void writeData(String data);
    String readData();
}

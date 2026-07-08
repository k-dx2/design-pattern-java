package com.kunal.designpatterns.structural.decorator.decorators;


import javax.xml.crypto.Data;

public abstract class DataSourceDecorator implements DataSource {

    private DataSource wrappee;

    DataSourceDecorator(DataSource source)
    {
        this.wrappee=source;
    }

    @Override
    public void writeData(String data) {
        wrappee.writeData(data);

    }

    @Override
    public String readData() {
        return wrappee.readData();
    }
}

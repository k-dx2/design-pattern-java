package com.kunal.designpatterns.structural.facade.medialibrary;

import javax.swing.text.View;

public class BitrateReader {
    public static VideoFile read(VideoFile file, Codec codec) {
        System.out.println("BitrateReader: reading file...");
        return file;
    }
    public static VideoFile convert(VideoFile buffer, Codec codec)
    {
        System.out.println("BitrateReader: writing file...");
        return buffer;
    }


}

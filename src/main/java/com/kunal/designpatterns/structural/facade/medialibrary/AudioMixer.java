package com.kunal.designpatterns.structural.facade.medialibrary;
import java.io.File;

public class AudioMixer {
    public File fix(VideoFile result)
    {
        System.out.println("AudioMixer: fixing Audio...");
        return new File("tmp");

    }
}

package com.kunal.designpatterns.structural.proxy;

import com.kunal.designpatterns.structural.proxy.downloader.YouTubeDownloader;
import com.kunal.designpatterns.structural.proxy.media_library.ThirdPartyYouTubeClass;
import com.kunal.designpatterns.structural.proxy.proxy.YouTubeCacheProxy;

public class Main {
    public static void main(String[] args)
    {
        YouTubeDownloader navieDownloader=new YouTubeDownloader(new ThirdPartyYouTubeClass());
        YouTubeDownloader smartDownloader=new YouTubeDownloader(new YouTubeCacheProxy());

        long naive =test(navieDownloader);
        long smart= test(smartDownloader);
        System.out.println("Time saved by caching proxy: "+(naive-smart)+"ms");

    }
    private static long test(YouTubeDownloader downloader)
    {
        long startTime=System.currentTimeMillis();
        //User behaviour in our app:
        downloader.renderPopularVideos();
        downloader.renderVideoPage("catzzzzzzzzz");
        downloader.renderPopularVideos();
        downloader.renderVideoPage("dancesvideoo");

        //Users might visit the same page quite often
        downloader.renderVideoPage("catzzzzzzzzz");
        downloader.renderVideoPage("someothervid");

        long estimatedTime=System.currentTimeMillis()-startTime;
        System.out.print("Time elapsed: " + estimatedTime + "ms\n");
        return estimatedTime;


    }
}

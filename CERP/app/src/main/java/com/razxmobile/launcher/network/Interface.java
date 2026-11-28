package com.razxmobile.launcher.network;

import com.razxmobile.launcher.model.News;
import com.razxmobile.launcher.model.Servers;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;

public interface Interface {
    @GET("https://wh3606.web3.maze-host.ru/brilliant-cdn/servers.json")
    Call<List<Servers>> getServers();

    @GET("https://wh3606.web3.maze-host.ru/brilliant-cdn/news.json")
    Call<List<News>> getNews();
}

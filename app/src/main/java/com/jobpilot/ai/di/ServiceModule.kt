package com.jobpilot.ai.di

import android.content.Context
import com.jobpilot.ai.data.local.dao.LearnedSelectorDao
import com.jobpilot.ai.service.AgentForegroundService
import com.jobpilot.ai.service.WebViewPipService
import com.jobpilot.ai.service.AgentWebViewManager
import com.jobpilot.ai.util.AgentController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ServiceModule {

    @Provides
    @Singleton
    fun provideAgentWebViewManager(
        @ApplicationContext context: Context,
        learnedDao: LearnedSelectorDao
    ): AgentWebViewManager {
        return AgentWebViewManager(
            context = context,
            webView = android.webkit.WebView(context).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
            },
            learnedDao = learnedDao,
            onVisionNeeded = { bitmap -> 
                // This will be implemented by the ViewModel/Service
                null
            },
            onLog = { msg -> android.util.Log.d("AgentWebView", msg) },
            onError = { msg -> android.util.Log.e("AgentWebView", msg) }
        )
    }

    @Provides
    @Singleton
    fun provideAgentController(
        agentWebViewManager: AgentWebViewManager,
        learnedDao: LearnedSelectorDao,
        @ApplicationContext context: Context
    ): AgentController {
        return AgentController(agentWebViewManager, learnedDao, context)
    }
}
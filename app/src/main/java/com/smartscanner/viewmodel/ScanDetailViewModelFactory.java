package com.smartscanner.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.smartscanner.repository.ScanRepository;

public class ScanDetailViewModelFactory implements ViewModelProvider.Factory {
    private final Application application;
    private final ScanRepository repository;

    public ScanDetailViewModelFactory(Application application, ScanRepository repository) {
        this.application = application;
        this.repository = repository;
    }

    @SuppressWarnings("unchecked")
    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(ScanDetailViewModel.class)) {
            return (T) new ScanDetailViewModel(application, repository);
        }
        throw new IllegalArgumentException("Unknown ViewModel class");
    }
}

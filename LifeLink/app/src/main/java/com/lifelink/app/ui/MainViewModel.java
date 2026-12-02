package com.lifelink.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.lifelink.app.data.Repository;
import com.lifelink.app.model.Donor;

import java.util.List;

public class MainViewModel extends AndroidViewModel {

    private final Repository repo;
    private final MutableLiveData<String[]> query =
            new MutableLiveData<>(new String[]{"", ""});

    public final LiveData<List<Donor>> donors;

    public MainViewModel(@NonNull Application app) {
        super(app);
        repo = Repository.get(app);
        donors = Transformations.switchMap(query, q -> repo.donors(q[0], q[1]));
    }

    public void setQuery(String group, String cityLower) {
        query.setValue(new String[]{group, cityLower});
    }
}

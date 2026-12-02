package com.lifelink.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.BloodRequest;

public class RequestsActivity extends AppCompatActivity {

    private Repository repo;
    private ListenerRegistration registration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_requests);
        setTitle("Blood requests");
        repo = Repository.get(this);

        TextView tvEmpty = findViewById(R.id.tvEmpty);
        RecyclerView rv = findViewById(R.id.rvRequests);
        rv.setLayoutManager(new LinearLayoutManager(this));

        RequestAdapter adapter = new RequestAdapter(repo.uid(), new RequestAdapter.Listener() {
            @Override
            public void onCall(BloodRequest r) {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + r.phone)));
            }

            @Override
            public void onFulfilled(BloodRequest r) {
                repo.markFulfilled(r.id, (ok, err) -> {
                    if (err != null) {
                        Toast.makeText(RequestsActivity.this, err, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
        rv.setAdapter(adapter);

        repo.requests().observe(this, list -> {
            adapter.submitList(list);
            tvEmpty.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.btnNew).setOnClickListener(v ->
                startActivity(new Intent(this, NewRequestActivity.class)));
    }

    @Override
    protected void onStart() {
        super.onStart();
        registration = repo.listenRequests((v, err) ->
                Toast.makeText(this, "Offline - showing saved requests", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (registration != null) registration.remove();
    }
}

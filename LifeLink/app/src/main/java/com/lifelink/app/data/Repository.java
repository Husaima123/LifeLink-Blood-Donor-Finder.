package com.lifelink.app.data;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;
import com.lifelink.app.model.BloodRequest;
import com.lifelink.app.model.Donor;
import com.lifelink.app.model.DonationRecord;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single source of truth: Firestore is the server, Room is the offline cache.
 * The UI only observes Room (LiveData).
 */
public class Repository {

    public interface Callback<T> {
        /** The value may be non-null on partial success even when error is non-null. */
        void onResult(T value, String error);
    }

    public static final class RequestCreationResult {
        public final String requestId;

        public RequestCreationResult(String requestId) {
            this.requestId = requestId;
        }
    }

    private static Repository INSTANCE;

    public static synchronized Repository get(Context c) {
        if (INSTANCE == null) INSTANCE = new Repository(c.getApplicationContext());
        return INSTANCE;
    }

    private final FirebaseFirestore fs = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final AppDatabase db;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private Repository(Context c) {
        db = AppDatabase.get(c);
    }

    public String uid() {
        return auth.getUid();
    }

    public void signOut() {
        signOut(null);
    }

    public void signOut(Callback<Boolean> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            finishSignOut(cb, null);
            return;
        }
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> fs.collection("users").document(currentUid)
                        .collection("fcmTokens").document(token).delete()
                        .addOnCompleteListener(task -> finishSignOut(cb,
                                task.isSuccessful() ? null : task.getException() == null
                                        ? "Could not remove notification token"
                                        : task.getException().getMessage())))
                .addOnFailureListener(error -> finishSignOut(cb, error.getMessage()));
    }

    private void finishSignOut(Callback<Boolean> cb, String tokenError) {
        auth.signOut();
        io.execute(db::clearAllTables);
        if (cb != null) cb.onResult(tokenError == null, tokenError);
    }

    // ---------------------------------------------------------------- donors

    public LiveData<List<Donor>> donors(String group, String cityLower) {
        return db.donorDao().search(group, cityLower);
    }

    /** Pull matching donors from Firestore into Room. */
    public void refreshDonors(String group, String district, Callback<Integer> cb) {
        Query q = fs.collection("donors");
        if (!group.isEmpty()) q = q.whereEqualTo("bloodGroup", group);
        if (!district.isEmpty()) q = q.whereEqualTo("district", district);
        q = q.whereEqualTo("isAvailable", true)
                .whereEqualTo("isVerified", true);
        q.orderBy("lastDonation", Query.Direction.ASCENDING)
                .limit(100)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Donor> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) list.add(Donor.from(d));
                    io.execute(() -> db.donorDao().replaceAll(list));
                    if (cb != null) cb.onResult(list.size(), null);
                })
                .addOnFailureListener(e -> {
                    if (cb != null) cb.onResult(null, e.getMessage());
                });
    }

    public void searchAvailableDonors(String group, String district,
                                      Callback<List<Donor>> cb) {
        Query q = fs.collection("donors");
        if (group != null && !group.isEmpty()) q = q.whereEqualTo("bloodGroup", group);
        if (district != null && !district.trim().isEmpty()) {
            q = q.whereEqualTo("district", district.trim());
        }
        q.whereEqualTo("isAvailable", true)
                .whereEqualTo("isVerified", true)
                .orderBy("lastDonation", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Donor> donors = new ArrayList<>();
                    for (QueryDocumentSnapshot document : snapshot) {
                        donors.add(Donor.from(document));
                    }
                    io.execute(() -> db.donorDao().replaceAll(donors));
                    cb.onResult(donors, null);
                })
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    /** Own profile (null value + null error = no profile yet). */
    public void loadProfile(Callback<Donor> cb) {
        String uid = uid();
        if (uid == null) {
            cb.onResult(null, "You must be signed in to load your donor profile");
            return;
        }
        DocumentReference ref = fs.collection("donors").document(uid);
        ref.get().addOnSuccessListener(d -> {
            if (!d.exists()) {
                loadAccountDonorProfile(uid, cb);
                return;
            }
            Donor donor = Donor.from(d);
            ref.collection("private").document("contact").get()
                    .addOnSuccessListener(c -> {
                        String p = c.getString("phone");
                        if (p == null) p = d.getString("phone");
                        donor.phone = p == null ? "" : p;
                        boolean authVerified = auth.getCurrentUser() != null
                                && auth.getCurrentUser().isEmailVerified();
                        if (d.contains("district") && d.contains("isAvailable")
                                && d.contains("isVerified") && d.contains("uid")
                                && d.contains("age")
                                && d.contains("city") && d.contains("cityLower")
                                && d.contains("showPhone") && d.contains("totalDonations")
                                && d.contains("createdAt") && d.contains("updatedAt")
                                && !d.contains("phone")
                                && (Boolean.TRUE.equals(d.getBoolean("isVerified")) == authVerified)) {
                            cb.onResult(donor, null);
                        } else {
                            migrateLegacyDonorProfile(uid, donor, cb);
                        }
                    })
                    .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
        }).addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    private void loadAccountDonorProfile(String uid, Callback<Donor> cb) {
        fs.collection("users").document(uid).get()
                .addOnSuccessListener(user -> {
                    if (!user.exists()) {
                        cb.onResult(null, null);
                        return;
                    }
                    Donor donor = new Donor();
                    donor.id = uid;
                    donor.name = text(user.getString("name"));
                    donor.bloodGroup = text(user.getString("bloodGroup"));
                    donor.city = text(user.getString("district"));
                    if (donor.city.isEmpty()) donor.city = text(user.getString("city"));
                    donor.cityLower = donor.city.toLowerCase(java.util.Locale.ROOT);
                    donor.phone = text(user.getString("phone"));
                    Long age = user.getLong("age");
                    donor.age = age == null ? 0 : age.intValue();
                    Boolean available = user.getBoolean("isAvailable");
                    donor.available = available != null && available;
                    Boolean showPhone = user.getBoolean("showPhone");
                    donor.showPhone = showPhone != null && showPhone;
                    Long lastDonation = user.getLong("lastDonated");
                    donor.lastDonation = lastDonation == null ? 0L : lastDonation;
                    Long totalDonations = user.getLong("totalDonations");
                    donor.totalDonations = totalDonations == null
                            ? 0 : totalDonations.intValue();
                    donor.isVerified = auth.getCurrentUser() != null
                            && auth.getCurrentUser().isEmailVerified();
                    cb.onResult(donor, null);
                })
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    private void migrateLegacyDonorProfile(String uid, Donor donor, Callback<Donor> cb) {
        fs.collection("users").document(uid).get()
                .addOnSuccessListener(user -> {
                    if (user.exists()) {
                        String name = user.getString("name");
                        if (name != null && !name.trim().isEmpty()) donor.name = name;
                        String group = user.getString("bloodGroup");
                        if (group != null && !group.trim().isEmpty()) donor.bloodGroup = group;
                        Long age = user.getLong("age");
                        if (age != null) donor.age = age.intValue();
                        String district = user.getString("district");
                        if (district == null || district.trim().isEmpty()) {
                            district = user.getString("city");
                        }
                        if (district != null && !district.trim().isEmpty()) {
                            donor.city = district;
                            donor.cityLower = district.toLowerCase(java.util.Locale.ROOT);
                        }
                        Boolean available = user.getBoolean("isAvailable");
                        if (available != null) donor.available = available;
                        Long lastDonation = user.getLong("lastDonated");
                        if (lastDonation != null) donor.lastDonation = lastDonation;
                        Long donationCount = user.getLong("totalDonations");
                        if (donationCount != null) donor.totalDonations = donationCount.intValue();
                        if (donor.phone.isEmpty()) {
                            String phone = user.getString("phone");
                            if (phone != null) donor.phone = phone;
                        }
                    }
                    donor.isVerified = auth.getCurrentUser() != null
                            && auth.getCurrentUser().isEmailVerified();
                    if (!hasCompleteDonorProfile(donor)) {
                        donor.profileExists = false;
                        cb.onResult(donor, null);
                        return;
                    }
                    saveProfile(donor, (saved, error) -> {
                        if (error != null || !Boolean.TRUE.equals(saved)) {
                            cb.onResult(null, error == null
                                    ? "Could not migrate donor profile" : error);
                            return;
                        }
                        donor.profileExists = true;
                        cb.onResult(donor, null);
                    });
                })
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    private boolean hasCompleteDonorProfile(Donor donor) {
        return donor.name.trim().length() >= 2
                && Arrays.asList("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
                        .contains(donor.bloodGroup)
                && donor.age >= 18 && donor.age <= 75
                && !donor.city.trim().isEmpty()
                && donor.phone.matches("\\+?[0-9]{7,15}");
    }

    public void saveProfile(Donor donor, Callback<Boolean> cb) {
        String uid = uid();
        if (uid == null) {
            cb.onResult(null, "You must be signed in to save your donor profile");
            return;
        }
        com.google.firebase.auth.FirebaseUser user = auth.getCurrentUser();
        if (user == null || !user.isEmailVerified()) {
            cb.onResult(null, "Verify your email before saving your donor profile");
            return;
        }
        user.getIdToken(true)
                .addOnSuccessListener(token -> {
                    if (!Boolean.TRUE.equals(token.getClaims().get("email_verified"))) {
                        cb.onResult(null,
                                "Email verification is not up to date. Sign in again and retry.");
                        return;
                    }
                    writeDonorProfile(uid, donor, cb);
                })
                .addOnFailureListener(e -> cb.onResult(null,
                        "Could not refresh account verification: " + e.getMessage()));
    }

    private void writeDonorProfile(String uid, Donor donor, Callback<Boolean> cb) {
        donor.id = uid;
        donor.city = donor.city.trim();
        donor.cityLower = donor.city.toLowerCase(java.util.Locale.ROOT);
        DocumentReference ref = fs.collection("donors").document(uid);
        DocumentReference userRef = fs.collection("users").document(uid);
        ref.get().addOnSuccessListener(existing -> {
            donor.isVerified = true;
            Map<String, Object> donorData = donor.toMap();
            Object createdAt = existing.get("createdAt");
            donorData.put("createdAt", createdAt instanceof com.google.firebase.Timestamp
                    ? createdAt : FieldValue.serverTimestamp());
            donorData.put("updatedAt", FieldValue.serverTimestamp());

            Map<String, Object> contact = new HashMap<>();
            contact.put("phone", donor.phone);
            Map<String, Object> accountProfile = new HashMap<>();
            accountProfile.put("name", donor.name);
            accountProfile.put("bloodGroup", donor.bloodGroup);
            accountProfile.put("age", donor.age);
            accountProfile.put("district", donor.city);
            accountProfile.put("phone", donor.phone);
            accountProfile.put("isAvailable", donor.available);
            accountProfile.put("isVerified", true);
            accountProfile.put("lastDonated", donor.lastDonation);

            WriteBatch batch = fs.batch();
            batch.set(ref, donorData);
            batch.set(ref.collection("private").document("contact"), contact);
            batch.update(userRef, accountProfile);
            batch.commit()
                    .addOnSuccessListener(v -> {
                        donor.profileExists = true;
                        io.execute(() -> db.donorDao().insert(donor));
                        cb.onResult(true, null);
                    })
                    .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
        }).addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public void updateAvailability(boolean available, Callback<Boolean> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "You must be signed in to update availability");
            return;
        }
        WriteBatch batch = fs.batch();
        batch.update(fs.collection("donors").document(currentUid),
                "available", available,
                "isAvailable", available,
                "updatedAt", FieldValue.serverTimestamp());
        batch.update(fs.collection("users").document(currentUid), "isAvailable", available);
        batch.commit().addOnSuccessListener(result -> {
                    io.execute(() -> db.donorDao().updateAvailability(currentUid, available));
                    cb.onResult(true, null);
                })
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public void loadDonationHistory(Callback<List<DonationRecord>> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "You must be signed in to load donation history");
            return;
        }
        fs.collection("donations").whereEqualTo("donorUid", currentUid).get()
                .addOnSuccessListener(snapshot -> {
                    List<DonationRecord> records = new ArrayList<>();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        records.add(DonationRecord.from(document));
                    }
                    Collections.sort(records, Comparator.comparingLong(
                            (DonationRecord record) -> record.date).reversed());
                    cb.onResult(records, null);
                })
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public void respondToRequest(BloodRequest request, Donor donor, Callback<String> cb) {
        String currentUid = uid();
        if (currentUid == null || donor == null || !currentUid.equals(donor.id)) {
            cb.onResult(null, "Sign in with your donor account to respond");
            return;
        }

        DocumentReference requestRef = fs.collection("bloodRequests").document(request.id);
        DocumentReference responseRef = fs.collection("donorResponses")
                .document(request.id).collection("donors").document(currentUid);
        fs.runTransaction((Transaction.Function<String>) transaction -> {
            DocumentSnapshot requestSnapshot = transaction.get(requestRef);
            DocumentSnapshot responseSnapshot = transaction.get(responseRef);
            if (!requestSnapshot.exists()
                    || !"open".equalsIgnoreCase(requestSnapshot.getString("status"))
                    || requestSnapshot.getString("requesterId") == null) {
                return "closed";
            }
            if (responseSnapshot.exists()) return "duplicate";

            String seekerUid = requestSnapshot.getString("requesterId");
            if (currentUid.equals(seekerUid)) return "own";
            Map<String, Object> response = new HashMap<>();
            response.put("requestId", request.id);
            response.put("donorUid", currentUid);
            response.put("seekerUid", seekerUid);
            response.put("donorName", donor.name);
            response.put("bloodGroup", donor.bloodGroup);
            response.put("status", "accepted");
            response.put("createdAt", FieldValue.serverTimestamp());
            transaction.set(responseRef, response);
            return "sent";
        }).addOnSuccessListener(result -> cb.onResult(result, null))
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public ListenerRegistration listenNotifications(Callback<List<DocumentSnapshot>> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "You must be signed in to receive notifications");
            return null;
        }
        return fs.collection("notifications").whereEqualTo("toUid", currentUid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        cb.onResult(null, error.getMessage());
                    } else if (snapshot != null) {
                        cb.onResult(snapshot.getDocuments(), null);
                    }
                });
    }

    public void loadDonorResponseIds(List<String> requestIds, Callback<Set<String>> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "You must be signed in to load donor responses");
            return;
        }
        if (requestIds == null) {
            cb.onResult(null, "No request IDs were supplied");
            return;
        }
        List<String> ids = new ArrayList<>(new HashSet<>(requestIds));
        if (ids.isEmpty()) {
            cb.onResult(new HashSet<>(), null);
            return;
        }

        List<Task<DocumentSnapshot>> reads = new ArrayList<>();
        for (String requestId : ids) {
            reads.add(fs.collection("donorResponses").document(requestId)
                    .collection("donors").document(currentUid).get());
        }
        Tasks.whenAllComplete(reads).addOnSuccessListener(completedReads -> {
            Set<String> respondedIds = new HashSet<>();
            for (int i = 0; i < completedReads.size(); i++) {
                Task<?> read = completedReads.get(i);
                if (!read.isSuccessful()) {
                    Exception error = read.getException();
                    cb.onResult(null, error == null
                            ? "Could not read donor response" : error.getMessage());
                    return;
                }
                DocumentSnapshot response = (DocumentSnapshot) read.getResult();
                if (response.exists()) respondedIds.add(ids.get(i));
            }
            cb.onResult(respondedIds, null);
        }).addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    public void markNotificationRead(String notificationId, Callback<Boolean> cb) {
        fs.collection("notifications").document(notificationId).update("read", true)
                .addOnSuccessListener(result -> cb.onResult(true, null))
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public void markAllNotificationsRead(Callback<Boolean> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "Sign in to update notifications");
            return;
        }
        fs.collection("notifications").whereEqualTo("toUid", currentUid).get()
                .addOnSuccessListener(snapshot -> {
                    List<DocumentSnapshot> unread = new ArrayList<>();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        if (!Boolean.TRUE.equals(document.getBoolean("read"))) {
                            unread.add(document);
                        }
                    }
                    commitNotificationReadBatch(unread, 0, cb);
                })
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    private void commitNotificationReadBatch(List<DocumentSnapshot> unread, int offset,
                                             Callback<Boolean> cb) {
        if (offset >= unread.size()) {
            cb.onResult(true, null);
            return;
        }
        WriteBatch batch = fs.batch();
        int end = Math.min(offset + 450, unread.size());
        for (int i = offset; i < end; i++) {
            batch.update(unread.get(i).getReference(), "read", true);
        }
        batch.commit()
                .addOnSuccessListener(result -> commitNotificationReadBatch(unread, end, cb))
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    public void loadNotificationPreference(Callback<Boolean> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "You must be signed in to load notification settings");
            return;
        }
        fs.collection("users").document(currentUid).get()
                .addOnSuccessListener(snapshot -> {
                    Boolean enabled = snapshot.getBoolean("notificationsEnabled");
                    cb.onResult(enabled == null || enabled, null);
                })
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public void updateNotificationPreference(boolean enabled, Callback<Boolean> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "You must be signed in to update notification settings");
            return;
        }
        fs.collection("users").document(currentUid).update("notificationsEnabled", enabled)
                .addOnSuccessListener(result -> cb.onResult(true, null))
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public void loadSavedDonorIds(Callback<Set<String>> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "Sign in to load saved donors");
            return;
        }
        fs.collection("users").document(currentUid).collection("savedDonors").get()
                .addOnSuccessListener(snapshot -> {
                    Set<String> ids = new HashSet<>();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        ids.add(document.getId());
                    }
                    cb.onResult(ids, null);
                })
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    public void setDonorSaved(String donorUid, boolean saved, Callback<Boolean> cb) {
        String currentUid = uid();
        if (currentUid == null || donorUid == null || donorUid.isEmpty()) {
            cb.onResult(null, "Sign in to save donors");
            return;
        }
        DocumentReference ref = fs.collection("users").document(currentUid)
                .collection("savedDonors").document(donorUid);
        Task<Void> task;
        if (saved) {
            Map<String, Object> data = new HashMap<>();
            data.put("donorUid", donorUid);
            data.put("savedAt", FieldValue.serverTimestamp());
            task = ref.set(data);
        } else {
            task = ref.delete();
        }
        task.addOnSuccessListener(result -> cb.onResult(true, null))
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    public void loadSavedDonors(Callback<List<Donor>> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "Sign in to load saved donors");
            return;
        }
        fs.collection("users").document(currentUid).collection("savedDonors").get()
                .addOnSuccessListener(saved -> {
                    List<Task<DocumentSnapshot>> reads = new ArrayList<>();
                    List<String> ids = new ArrayList<>();
                    for (DocumentSnapshot document : saved.getDocuments()) {
                        ids.add(document.getId());
                        reads.add(fs.collection("donors").document(document.getId()).get());
                    }
                    Tasks.whenAllComplete(reads).addOnSuccessListener(completed -> {
                        List<Donor> donors = new ArrayList<>();
                        for (int i = 0; i < completed.size(); i++) {
                            Task<?> read = completed.get(i);
                            if (!read.isSuccessful()) {
                                Exception error = read.getException();
                                cb.onResult(null, error == null
                                        ? "Could not load a saved donor" : error.getMessage());
                                return;
                            }
                            DocumentSnapshot donorSnapshot = (DocumentSnapshot) read.getResult();
                            if (donorSnapshot.exists()) donors.add(Donor.from(donorSnapshot));
                        }
                        cb.onResult(donors, null);
                    }).addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
                })
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    /** Fails (permission denied) when the donor keeps the number private. */
    public void fetchPhone(String donorId, Callback<String> cb) {
        fs.collection("donors").document(donorId)
                .collection("private").document("contact").get()
                .addOnSuccessListener(d -> cb.onResult(d.getString("phone"), null))
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    // -------------------------------------------------------------- requests

    public LiveData<List<BloodRequest>> requests() {
        return db.requestDao().open();
    }

    /** Realtime open requests -> Room. Remove the registration in onStop(). */
    public ListenerRegistration listenRequests(Callback<Boolean> onError) {
        return fs.collection("bloodRequests")
                .whereIn("status", Arrays.asList("open", "Open"))
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        if (onError != null) onError.onResult(null, e.getMessage());
                        return;
                    }
                    if (snap == null) return;
                    List<BloodRequest> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) list.add(BloodRequest.from(d));
                    Collections.sort(list, Comparator.comparingLong(
                            (BloodRequest request) -> request.createdAt).reversed());
                    List<BloodRequest> latestRequests = list.size() > 50
                            ? new ArrayList<>(list.subList(0, 50)) : list;
                    io.execute(() -> db.requestDao().replaceAll(latestRequests));
                });
    }

    public ListenerRegistration listenMyRequests(Callback<List<BloodRequest>> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "Sign in to view your requests");
            return null;
        }
        return fs.collection("bloodRequests").whereEqualTo("requesterId", currentUid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        cb.onResult(null, error.getMessage());
                        return;
                    }
                    if (snapshot == null) return;
                    List<BloodRequest> requests = new ArrayList<>();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        requests.add(BloodRequest.from(document));
                    }
                    Collections.sort(requests, Comparator.comparingLong(
                            (BloodRequest request) -> request.createdAt).reversed());
                    cb.onResult(requests, null);
                });
    }

    public void loadRequestResponses(String requestId, Callback<List<DocumentSnapshot>> cb) {
        if (requestId == null || requestId.isEmpty()) {
            cb.onResult(null, "Request ID is missing");
            return;
        }
        fs.collection("donorResponses").document(requestId).collection("donors").get()
                .addOnSuccessListener(snapshot -> cb.onResult(snapshot.getDocuments(), null))
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    public void createRequest(BloodRequest r, Callback<RequestCreationResult> cb) {
        String currentUid = uid();
        if (currentUid == null) {
            cb.onResult(null, "Sign in to submit a blood request");
            return;
        }
        if (r == null || r.requesterName == null || r.requesterName.trim().length() < 2
                || r.requesterName.trim().length() > 60
                || r.hospital == null || r.hospital.trim().length() < 2
                || r.hospital.trim().length() > 100
                || r.city == null || r.city.trim().isEmpty() || r.city.trim().length() > 60
                || r.units < 1 || r.units > 10
                || !Arrays.asList("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
                        .contains(r.bloodGroup)
                || !Arrays.asList("Normal", "Urgent", "Emergency").contains(r.urgency)
                || r.phone == null || !r.phone.matches("\\+?[0-9]{7,15}")
                || (r.note != null && r.note.length() > 300)) {
            cb.onResult(null, "Request details are incomplete or invalid");
            return;
        }

        r.requesterId = currentUid;
        r.seekerUid = currentUid;
        r.city = r.city.trim();
        r.hospital = r.hospital.trim();
        fs.collection("bloodRequests").add(r.toMap())
                .addOnSuccessListener(requestRef -> cb.onResult(
                        new RequestCreationResult(requestRef.getId()), null))
                .addOnFailureListener(error -> cb.onResult(null, error.getMessage()));
    }

    public void markFulfilled(String requestId, Callback<Boolean> cb) {
        updateRequestStatus(requestId, "fulfilled", cb);
    }

    public void closeRequest(String requestId, Callback<Boolean> cb) {
        updateRequestStatus(requestId, "closed", cb);
    }

    private void updateRequestStatus(String requestId, String status, Callback<Boolean> cb) {
        if (!"fulfilled".equals(status) && !"closed".equals(status)) {
            cb.onResult(null, "Unsupported request status");
            return;
        }
        fs.collection("bloodRequests").document(requestId).update("status", status)
                .addOnSuccessListener(v -> cb.onResult(true, null))
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}

package cz.cvut.fel.mars.servicedata.ingestion.service;

import cz.cvut.fel.mars.servicedata.ingestion.api.dto.IngestionProfileRequest;
import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionProfile;
import cz.cvut.fel.mars.servicedata.ingestion.repository.IngestionProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class IngestionProfileService {

    private final IngestionProfileRepository ingestionProfileRepository;

    public IngestionProfileService(IngestionProfileRepository ingestionProfileRepository) {
        this.ingestionProfileRepository = ingestionProfileRepository;
    }

    @Transactional(readOnly = true)
    public List<IngestionProfile> findEnabledProfiles() {
        return ingestionProfileRepository.findByEnabledTrueOrderByProfileKeyAsc();
    }

    @Transactional(readOnly = true)
    public List<IngestionProfile> findAllProfiles() {
        return ingestionProfileRepository.findAllByOrderByProfileKeyAsc();
    }

    @Transactional(readOnly = true)
    public Optional<IngestionProfile> findByProfileKey(String profileKey) {
        if (profileKey == null || profileKey.isBlank()) {
            return Optional.empty();
        }

        return ingestionProfileRepository.findByProfileKey(profileKey.trim());
    }

    @Transactional(readOnly = true)
    public boolean existsByProfileKey(String profileKey) {
        if (profileKey == null || profileKey.isBlank()) {
            return false;
        }

        return ingestionProfileRepository.existsByProfileKey(profileKey.trim());
    }

    @Transactional
    public IngestionProfile createProfile(IngestionProfileRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Profile request must not be null");
        }

        if (request.profileKey() == null || request.profileKey().isBlank()) {
            throw new IllegalArgumentException("profileKey must not be blank");
        }

        String profileKey = request.profileKey().trim();

        if (ingestionProfileRepository.existsByProfileKey(profileKey)) {
            throw new IllegalStateException("Profile already exists: " + profileKey);
        }

        IngestionProfile profile = new IngestionProfile();
        profile.setProfileKey(profileKey);

        applyRequest(profile, request, false);
        normalizeProfile(profile);

        return ingestionProfileRepository.save(profile);
    }

    @Transactional
    public Optional<IngestionProfile> updateProfile(String profileKey, IngestionProfileRequest request) {
        if (request == null || profileKey == null || profileKey.isBlank()) {
            return Optional.empty();
        }

        return ingestionProfileRepository.findByProfileKey(profileKey.trim())
                .map(profile -> {
                    applyRequest(profile, request, true);
                    normalizeProfile(profile);
                    return ingestionProfileRepository.save(profile);
                });
    }

    @Transactional
    public IngestionProfile save(IngestionProfile profile) {
        normalizeProfile(profile);
        return ingestionProfileRepository.save(profile);
    }

    @Transactional
    public Optional<IngestionProfile> setEnabled(String profileKey, boolean enabled) {
        if (profileKey == null || profileKey.isBlank()) {
            return Optional.empty();
        }

        return ingestionProfileRepository.findByProfileKey(profileKey.trim())
                .map(profile -> {
                    profile.setEnabled(enabled);
                    normalizeProfile(profile);
                    return ingestionProfileRepository.save(profile);
                });
    }

    @Transactional
    public List<IngestionProfile> setAllEnabled(boolean enabled) {
        List<IngestionProfile> profiles = ingestionProfileRepository.findAllByOrderByProfileKeyAsc();

        for (IngestionProfile profile : profiles) {
            profile.setEnabled(enabled);
            normalizeProfile(profile);
        }

        return ingestionProfileRepository.saveAll(profiles);
    }

    private void applyRequest(
            IngestionProfile profile,
            IngestionProfileRequest request,
            boolean ignoreProfileKey
    ) {
        if (!ignoreProfileKey && request.profileKey() != null) {
            profile.setProfileKey(request.profileKey().trim());
        }

        if (request.enabled() != null) {
            profile.setEnabled(request.enabled());
        }

        if (request.q() != null) {
            profile.setQ(request.q());
        }

        if (request.fq() != null) {
            profile.setFq(normalizeStringList(request.fq()));
        }

        if (request.rows() != null) {
            profile.setRows(request.rows());
        }

        if (request.fl() != null) {
            profile.setFl(normalizeStringList(request.fl()));
        }

        if (request.maxPagesPerRun() != null) {
            profile.setMaxPagesPerRun(request.maxPagesPerRun());
        }

        if (request.maxProductsPerRun() != null) {
            profile.setMaxProductsPerRun(request.maxProductsPerRun());
        }
    }

    private void normalizeProfile(IngestionProfile profile) {
        if (profile.getProfileKey() != null) {
            profile.setProfileKey(profile.getProfileKey().trim());
        }

        if (profile.getQ() == null || profile.getQ().isBlank()) {
            profile.setQ("*:*");
        } else {
            profile.setQ(profile.getQ().trim());
        }

        if (profile.getRows() == null || profile.getRows() <= 0) {
            profile.setRows(20);
        }

        if (profile.getMaxPagesPerRun() == null || profile.getMaxPagesPerRun() <= 0) {
            profile.setMaxPagesPerRun(2);
        }

        if (profile.getMaxProductsPerRun() == null || profile.getMaxProductsPerRun() <= 0) {
            profile.setMaxProductsPerRun(100);
        }

        if (profile.getFq() == null) {
            profile.setFq(new ArrayList<>());
        } else {
            profile.setFq(normalizeStringList(profile.getFq()));
        }

        if (profile.getFl() == null) {
            profile.setFl(new ArrayList<>());
        } else {
            profile.setFl(normalizeStringList(profile.getFl()));
        }
    }

    private List<String> normalizeStringList(List<String> values) {
        return values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .distinct()
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }
}

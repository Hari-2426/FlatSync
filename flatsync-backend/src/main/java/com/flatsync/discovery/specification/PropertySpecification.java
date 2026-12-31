package com.flatsync.discovery.specification;

import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.requestdtos.PropertyFilterRequestDTO;
import com.flatsync.listing.entity.Amenity;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingLocation;
import com.flatsync.listing.entity.ListingPreference;
import com.flatsync.listing.entity.ListingPricing;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.PreferredLocality;
import com.flatsync.preference.enums.FurnishingPreference;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Database-level JPA Specification for Property Discovery.
 * Joins strictly to the PUBLISHED revision snapshot (publishedRevisionId) and
 * enforces ACTIVE listing + ACTIVE owner visibility on every query.
 */
public final class PropertySpecification {

    private PropertySpecification() {
    }

    public static Specification<FlatListing> buildDiscoverySpec(PropertyFilterRequestDTO filter) {
        return buildDiscoverySpec(filter, null);
    }

    public static Specification<FlatListing> buildActiveCountSpec(String canonicalCity) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), ListingStatus.ACTIVE));
            predicates.add(cb.equal(root.get("moderationStatus"), "CLEAR"));
            predicates.add(cb.isNotNull(root.get("publishedRevisionId")));

            Join<FlatListing, User> ownerJoin = root.join("owner", JoinType.INNER);
            predicates.add(cb.equal(ownerJoin.get("accountStatus"), AccountStatus.ACTIVE));

            if (canonicalCity != null && !canonicalCity.isBlank()) {
                Root<FlatListingRevision> rev = query.from(FlatListingRevision.class);
                predicates.add(cb.equal(rev.get("id"), root.get("publishedRevisionId")));
                Join<FlatListingRevision, ListingLocation> loc = rev.join("location", JoinType.LEFT);
                String norm = DiscoveryConstants.normalizeCity(canonicalCity).toLowerCase();
                predicates.add(cb.equal(cb.lower(cb.coalesce(loc.get("city"), "")), norm));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<FlatListing> buildDiscoverySpec(
            PropertyFilterRequestDTO filter,
            DiscoveryPreference prefForRanking
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Strict publication & account visibility
            predicates.add(cb.equal(root.get("status"), ListingStatus.ACTIVE));
            predicates.add(cb.equal(root.get("moderationStatus"), "CLEAR"));
            predicates.add(cb.isNotNull(root.get("publishedRevisionId")));

            Join<FlatListing, User> ownerJoin = root.join("owner", JoinType.INNER);
            predicates.add(cb.equal(ownerJoin.get("accountStatus"), AccountStatus.ACTIVE));

            // Correlated root against the PUBLISHED revision only (never drafts!)
            Root<FlatListingRevision> rev = query.from(FlatListingRevision.class);
            predicates.add(cb.equal(rev.get("id"), root.get("publishedRevisionId")));

            Join<FlatListingRevision, ListingLocation> loc = rev.join("location", JoinType.LEFT);
            Join<FlatListingRevision, ListingPricing> pricing = rev.join("pricing", JoinType.LEFT);
            Join<FlatListingRevision, ListingPreference> pref = rev.join("preference", JoinType.LEFT);

            if (filter != null) {
                // Exclude user's own listings when requested (e.g., Dashboard Recommendations)
                if (filter.getExcludeOwnerId() != null) {
                    predicates.add(cb.notEqual(ownerJoin.get("id"), filter.getExcludeOwnerId()));
                }

                // Free-text search: city (with alias), locality, title, BHK, property type
                if (filter.getSearch() != null && !filter.getSearch().isBlank()) {
                    String raw = filter.getSearch().trim().toLowerCase();
                    String normalizedAlias = DiscoveryConstants.CITY_ALIASES.get(raw);
                    String pattern = "%" + raw + "%";

                    List<Predicate> orPreds = new ArrayList<>();
                    orPreds.add(cb.like(cb.lower(cb.coalesce(loc.get("city"), "")), pattern));
                    orPreds.add(cb.like(cb.lower(cb.coalesce(loc.get("locality"), "")), pattern));
                    orPreds.add(cb.like(cb.lower(cb.coalesce(rev.get("listingTitle"), "")), pattern));
                    orPreds.add(cb.like(cb.lower(rev.get("bhkConfiguration").as(String.class)), pattern.replace(" ", "_")));
                    orPreds.add(cb.like(cb.lower(rev.get("propertyType").as(String.class)), pattern.replace(" ", "_")));

                    if (normalizedAlias != null) {
                        orPreds.add(cb.like(
                                cb.lower(cb.coalesce(loc.get("city"), "")),
                                "%" + normalizedAlias.toLowerCase() + "%"
                        ));
                    }
                    predicates.add(cb.or(orPreds.toArray(new Predicate[0])));
                }

                // Exact city filter (normalized)
                if (filter.getCity() != null && !filter.getCity().isBlank()) {
                    String norm = DiscoveryConstants.normalizeCity(filter.getCity()).toLowerCase();
                    predicates.add(cb.equal(cb.lower(cb.coalesce(loc.get("city"), "")), norm));
                }

                // Localities (OR within list)
                if (filter.getLocalities() != null && !filter.getLocalities().isEmpty()) {
                    List<String> lowerLocs = filter.getLocalities().stream()
                            .map(s -> s.trim().toLowerCase())
                            .toList();
                    predicates.add(cb.lower(loc.get("locality")).in(lowerLocs));
                }

                // Listing type tab
                if (filter.getListingType() != null) {
                    predicates.add(cb.equal(rev.get("listingType"), filter.getListingType()));
                }

                // Property types (OR)
                if (filter.getPropertyTypes() != null && !filter.getPropertyTypes().isEmpty()) {
                    predicates.add(rev.get("propertyType").in(filter.getPropertyTypes()));
                }

                // BHK configurations (OR)
                if (filter.getConfigurations() != null && !filter.getConfigurations().isEmpty()) {
                    predicates.add(rev.get("bhkConfiguration").in(filter.getConfigurations()));
                }

                // Furnishing types (OR)
                if (filter.getFurnishingTypes() != null && !filter.getFurnishingTypes().isEmpty()) {
                    predicates.add(rev.get("furnishingStatus").in(filter.getFurnishingTypes()));
                }

                // Budget & pricing
                if (filter.getMinimumRent() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(pricing.get("monthlyRent"), filter.getMinimumRent()));
                }
                if (filter.getMaximumRent() != null) {
                    predicates.add(cb.lessThanOrEqualTo(pricing.get("monthlyRent"), filter.getMaximumRent()));
                }
                if (filter.getMaximumDeposit() != null) {
                    predicates.add(cb.or(
                            cb.isNull(pricing.get("securityDeposit")),
                            cb.lessThanOrEqualTo(pricing.get("securityDeposit"), filter.getMaximumDeposit())
                    ));
                }
                if (Boolean.TRUE.equals(filter.getBrokerageFree())) {
                    predicates.add(cb.or(
                            cb.isNull(pricing.get("brokerageCharges")),
                            cb.equal(pricing.get("brokerageCharges"), BigDecimal.ZERO)
                    ));
                }
                if (Boolean.TRUE.equals(filter.getNegotiable())) {
                    predicates.add(cb.isTrue(pricing.get("negotiable")));
                }

                // Availability in Asia/Kolkata business timezone
                if (Boolean.TRUE.equals(filter.getAvailableNow())) {
                    LocalDate today = LocalDate.now(DiscoveryConstants.BUSINESS_ZONE);
                    predicates.add(cb.or(
                            cb.isTrue(rev.get("availableImmediately")),
                            cb.lessThanOrEqualTo(rev.get("availableFrom"), today)
                    ));
                } else if (filter.getAvailableBy() != null) {
                    predicates.add(cb.or(
                            cb.isTrue(rev.get("availableImmediately")),
                            cb.lessThanOrEqualTo(rev.get("availableFrom"), filter.getAvailableBy())
                    ));
                }

                // Amenities (AND — listing MUST include ALL selected amenities)
                if (filter.getAmenities() != null && !filter.getAmenities().isEmpty()) {
                    List<String> reqCodes = filter.getAmenities().stream()
                            .map(c -> c.trim().toUpperCase())
                            .distinct()
                            .toList();
                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<FlatListingRevision> subRev = sub.from(FlatListingRevision.class);
                    Join<FlatListingRevision, Amenity> subAmenity = subRev.join("amenities", JoinType.INNER);
                    sub.select(cb.countDistinct(subAmenity.get("code")))
                            .where(
                                    cb.equal(subRev.get("id"), rev.get("id")),
                                    subAmenity.get("code").in(reqCodes)
                            );
                    predicates.add(cb.equal(sub, (long) reqCodes.size()));
                }

                // Confirmed household / lifestyle policies ONLY (never owner's personal profile!)
                addEqualsIgnoreCase(cb, predicates, pref.get("foodPreference"), filter.getFoodPreference());
                addEqualsIgnoreCase(cb, predicates, pref.get("smokingPolicy"), filter.getSmokingPolicy());
                addEqualsIgnoreCase(cb, predicates, pref.get("drinkingPolicy"), filter.getDrinkingPolicy());
                addEqualsIgnoreCase(cb, predicates, pref.get("petPolicy"), filter.getPetPolicy());
                addEqualsIgnoreCase(cb, predicates, pref.get("guestPolicy"), filter.getGuestPolicy());
                addEqualsIgnoreCase(cb, predicates, pref.get("cleanlinessPreference"), filter.getCleanlinessPreference());
                addEqualsIgnoreCase(cb, predicates, pref.get("sleepSchedule"), filter.getSleepSchedule());
            }

            // Apply stable sorting with id tie-breaker on non-count queries
            Class<?> resultType = query.getResultType();
            if (resultType != Long.class && resultType != long.class) {
                var sortType = (filter != null && filter.getSort() != null)
                        ? filter.getSort()
                        : com.flatsync.discovery.enums.PropertySortType.RECOMMENDED;
                switch (sortType) {
                    case RENT_ASC -> query.orderBy(
                            cb.asc(cb.coalesce(pricing.get("monthlyRent"), BigDecimal.valueOf(Double.MAX_VALUE))),
                            cb.desc(root.get("publishedAt")),
                            cb.asc(root.get("id"))
                    );
                    case RENT_DESC -> query.orderBy(
                            cb.desc(cb.coalesce(pricing.get("monthlyRent"), BigDecimal.ZERO)),
                            cb.desc(root.get("publishedAt")),
                            cb.asc(root.get("id"))
                    );
                    case AVAILABLE_SOONEST -> {
                        Expression<Integer> immRank = cb.<Integer>selectCase()
                                .when(cb.isTrue(rev.get("availableImmediately")), 0)
                                .otherwise(1);
                        query.orderBy(
                                cb.asc(immRank),
                                cb.asc(rev.get("availableFrom")),
                                cb.desc(root.get("publishedAt")),
                                cb.asc(root.get("id"))
                        );
                    }
                    case NEWEST -> query.orderBy(
                            cb.desc(root.get("publishedAt")),
                            cb.desc(root.get("id"))
                    );
                    case RECOMMENDED -> {
                        if (prefForRanking != null) {
                            List<Order> orders = buildRecommendedOrders(cb, root, rev, loc, pricing, filter, prefForRanking);
                            query.orderBy(orders);
                        } else {
                            query.orderBy(
                                    cb.desc(root.get("publishedAt")),
                                    cb.desc(root.get("id"))
                            );
                        }
                    }
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static List<Order> buildRecommendedOrders(
            CriteriaBuilder cb,
            Root<FlatListing> root,
            Root<FlatListingRevision> rev,
            Join<FlatListingRevision, ListingLocation> loc,
            Join<FlatListingRevision, ListingPricing> pricing,
            PropertyFilterRequestDTO filter,
            DiscoveryPreference pref
    ) {
        String activeCity = (filter != null && filter.getCity() != null && !filter.getCity().isBlank())
                ? DiscoveryConstants.normalizeCity(filter.getCity()).toLowerCase()
                : null;
        String prefCity = pref.getPreferredCity() != null && !pref.getPreferredCity().isBlank()
                ? DiscoveryConstants.normalizeCity(pref.getPreferredCity()).toLowerCase()
                : null;

        boolean prefCityMatchesContext = prefCity != null && (activeCity == null || activeCity.equals(prefCity));

        List<String> prefLocs = (prefCityMatchesContext && pref.getPreferredLocalities() != null)
                ? pref.getPreferredLocalities().stream()
                .map(PreferredLocality::getLocalityName)
                .filter(Objects::nonNull)
                .map(s -> s.trim().toLowerCase())
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList()
                : List.of();

        BigDecimal minBudget = pref.getMinimumBudget();
        BigDecimal maxBudget = pref.getMaximumBudget();
        boolean hasBudget = minBudget != null || maxBudget != null;

        Predicate inPrefCity = prefCityMatchesContext
                ? cb.equal(cb.lower(cb.coalesce(loc.get("city"), "")), prefCity)
                : null;
        Predicate inPrefLocality = !prefLocs.isEmpty()
                ? cb.lower(cb.coalesce(loc.get("locality"), "")).in(prefLocs)
                : null;

        Predicate inBudget = null;
        if (hasBudget) {
            List<Predicate> bPreds = new ArrayList<>();
            bPreds.add(cb.isNotNull(pricing.get("monthlyRent")));
            if (minBudget != null) {
                bPreds.add(cb.greaterThanOrEqualTo(pricing.get("monthlyRent"), minBudget));
            }
            if (maxBudget != null) {
                bPreds.add(cb.lessThanOrEqualTo(pricing.get("monthlyRent"), maxBudget));
            }
            inBudget = cb.and(bPreds.toArray(new Predicate[0]));
        }

        CriteriaBuilder.Case<Integer> primaryCase = cb.selectCase();
        boolean hasCase = false;
        if (inPrefLocality != null && inBudget != null) {
            primaryCase = primaryCase.when(cb.and(inPrefLocality, inBudget), 0);
            hasCase = true;
        }
        if (inPrefCity != null && inBudget != null) {
            primaryCase = primaryCase.when(cb.and(inPrefCity, inBudget), 1);
            hasCase = true;
        }
        if (inPrefLocality != null) {
            primaryCase = primaryCase.when(inPrefLocality, 2);
            hasCase = true;
        }
        if (inPrefCity != null) {
            primaryCase = primaryCase.when(inPrefCity, 3);
            hasCase = true;
        }
        if (inBudget != null) {
            primaryCase = primaryCase.when(inBudget, 4);
            hasCase = true;
        }

        List<Order> orders = new ArrayList<>();
        if (hasCase) {
            orders.add(cb.asc(primaryCase.otherwise(5)));
        }

        if (pref.getFurnishingPreference() != null
                && pref.getFurnishingPreference() != FurnishingPreference.FLEXIBLE) {
            Expression<Integer> furnRank = cb.<Integer>selectCase()
                    .when(cb.equal(rev.get("furnishingStatus"), pref.getFurnishingPreference()), 0)
                    .otherwise(1);
            orders.add(cb.asc(furnRank));
        }

        if (pref.getRoomSharingPreference() != null) {
            ListingType desiredType = null;
            if (pref.getRoomSharingPreference() == RoomSharingPreference.PRIVATE_ROOM) {
                desiredType = ListingType.PRIVATE_ROOM;
            } else if (pref.getRoomSharingPreference() == RoomSharingPreference.DOUBLE_SHARING
                    || pref.getRoomSharingPreference() == RoomSharingPreference.TRIPLE_SHARING) {
                desiredType = ListingType.SHARED_ROOM;
            }
            if (desiredType != null) {
                Expression<Integer> typeRank = cb.<Integer>selectCase()
                        .when(cb.equal(rev.get("listingType"), desiredType), 0)
                        .otherwise(1);
                orders.add(cb.asc(typeRank));
            }
        }

        orders.add(cb.desc(root.get("publishedAt")));
        orders.add(cb.desc(root.get("id")));
        return orders;
    }

    private static void addEqualsIgnoreCase(
            jakarta.persistence.criteria.CriteriaBuilder cb,
            List<Predicate> predicates,
            Expression<String> path,
            String value
    ) {
        if (value != null && !value.isBlank() && !"NO_PREFERENCE".equalsIgnoreCase(value.trim())) {
            predicates.add(cb.equal(cb.upper(cb.coalesce(path, "")), value.trim().toUpperCase()));
        }
    }
}

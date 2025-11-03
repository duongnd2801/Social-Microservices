package com.duong.profile.repository;

import com.duong.profile.entity.UserProfile;
import com.duong.profile.dto.response.projection.SuggestedUserRow;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserProfileRepository extends Neo4jRepository<UserProfile, String> {

    @Query("""
      MATCH (p:user_profile {userId:$userId})
      OPTIONAL MATCH (p)-[:FOLLOWS]->(fol:user_profile)
      OPTIONAL MATCH (f:user_profile)-[:FOLLOWS]->(p)
      RETURN p, collect(DISTINCT fol) AS following, collect(DISTINCT f) AS followers
    """)
    Optional<UserProfile> loadProfileGraph(String userId);

    Optional<UserProfile> findByUserId(String userId);

    // Tìm user nhìn thấy được đối với 'me'
    @Query("""
      MATCH (cand:user_profile)
      WHERE toLower(cand.username) CONTAINS toLower($q)
        AND (
              cand.visibility = 'PUBLIC'
           OR cand.userId = $me
           OR (
                cand.visibility = 'FRIENDS' AND
                EXISTS {
                  MATCH (m:user_profile {userId:$me}),
                        (cand)-[:FOLLOWS]->(m),
                        (m)-[:FOLLOWS]->(cand)
                }
              )
        )
      RETURN cand
      ORDER BY cand.username ASC
      SKIP $skip LIMIT $limit
    """)
    List<UserProfile> searchVisibleUsers(String me, String q, long skip, long limit);

    List<UserProfile> findAllByUsernameLike(String username);

    @Query("""
      MATCH (a:user_profile {userId:$followerId})
      MATCH (b:user_profile {userId:$targetId})
      MERGE (a)-[:FOLLOWS]->(b)
    """)
    void follow(String followerId, String targetId);

    @Query("""
      MATCH (a:user_profile {userId:$followerId})-[r:FOLLOWS]->(b:user_profile {userId:$targetId})
      DELETE r
    """)
    void unfollow(String followerId, String targetId);

    @Query("""
      MATCH (:user_profile {userId:$userId})-[:FOLLOWS]->(u:user_profile)
      RETURN u
      ORDER BY u.username
      SKIP $skip LIMIT $limit
    """)
    List<UserProfile> findFollowingPage(String userId, long skip, long limit);

    @Query("""
      MATCH (u:user_profile)-[:FOLLOWS]->(:user_profile {userId:$userId})
      RETURN u
      ORDER BY u.username
      SKIP $skip LIMIT $limit
    """)
    List<UserProfile> findFollowersPage(String userId, long skip, long limit);

    @Query("""
      MATCH (:user_profile {userId:$userId})-[:FOLLOWS]->(u:user_profile)
      RETURN count(u)
    """)
    long countFollowing(String userId);

    @Query("""
      MATCH (u:user_profile)-[:FOLLOWS]->(:user_profile {userId:$userId})
      RETURN count(u)
    """)
    long countFollowers(String userId);

    @Query("""
      MATCH (a:user_profile {userId:$userId1})-[:FOLLOWS]->(b:user_profile {userId:$userId2}),
            (b)-[:FOLLOWS]->(a)
      RETURN COUNT(*) > 0
    """)
    boolean existsMutualFollow(String userId1, String userId2);

    // Gợi ý theo mutuals (bỏ PRIVATE)
    @Query("""
      MATCH (me:user_profile {userId:$me})-[:FOLLOWS]->(:user_profile)-[:FOLLOWS]->(cand:user_profile)
      WHERE cand.userId <> $me
        AND NOT (me)-[:FOLLOWS]->(cand)
        AND cand.visibility <> 'PRIVATE'
      WITH cand, count(*) AS mutuals
      WHERE mutuals >= 1
      RETURN cand.userId AS userId,
             cand.username AS username,
             COALESCE(cand.avatar,'') AS avatar,
             mutuals AS mutuals
      ORDER BY mutuals DESC, username ASC
      SKIP $skip LIMIT $limit
    """)
    List<SuggestedUserRow> suggestByMutuals(String me, long skip, long limit);

    @Query("""
      MATCH (me:user_profile {userId:$me})-[:FOLLOWS]->(:user_profile)-[:FOLLOWS]->(cand:user_profile)
      WHERE cand.userId <> $me
        AND NOT (me)-[:FOLLOWS]->(cand)
        AND cand.visibility <> 'PRIVATE'
      RETURN count(DISTINCT cand)
    """)
    long countMutualSuggestions(String me);

    // Fallback phổ biến (bỏ PRIVATE)
    @Query("""
      MATCH (cand:user_profile)
      WHERE cand.userId <> $me
        AND cand.visibility <> 'PRIVATE'
        AND NOT EXISTS { MATCH (me:user_profile {userId:$me})-[:FOLLOWS]->(cand) }
      OPTIONAL MATCH (f:user_profile)-[:FOLLOWS]->(cand)
      WITH cand, count(f) AS followers
      WHERE followers >= 1
      RETURN cand.userId AS userId,
             cand.username AS username,
             COALESCE(cand.avatar,'') AS avatar,
             followers AS mutuals
      ORDER BY followers DESC, username ASC
      SKIP $skip LIMIT $limit
    """)
    List<SuggestedUserRow> suggestPopular(String me, long skip, long limit);

    @Query("""
      MATCH (cand:user_profile)
      WHERE cand.userId <> $me
        AND cand.visibility <> 'PRIVATE'
        AND NOT EXISTS { MATCH (me:user_profile {userId:$me})-[:FOLLOWS]->(cand) }
      RETURN count(DISTINCT cand)
    """)
    long countPopularSuggestions(String me);
}

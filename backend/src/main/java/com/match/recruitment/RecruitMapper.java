package com.match.recruitment;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.*;

@Mapper
public interface RecruitMapper {
    record Company(long id, long ownerId, String companyName, String creditCode, String state) {}
    record Job(long id, long companyId, String companyName, String title, String city,
               String details, String skills, String state) {}
    record Resume(long id, long seekerId, String body, String skills, String education) {}
    record Delivery(long id, long jobId, String title, long resumeId, long seekerId, int score,
                    String state, LocalDateTime appliedAt, LocalDateTime startsAt, String place) {}
    record Message(long id, String content, int isRead, LocalDateTime sentAt) {}
    record Stats(long companies, long jobs, long deliveries, long interviews) {}

    @Select("SELECT SEQ_RECRUIT.NEXTVAL FROM DUAL")
    long nextId();

    @Insert("INSERT INTO RC_COMPANY(ID,OWNER_ID,COMPANY_NAME,CREDIT_CODE) VALUES(#{id},#{ownerId},#{companyName},#{creditCode})")
    void insertCompany(Company company);

    @Select("SELECT * FROM RC_COMPANY WHERE ID=#{id}")
    Company company(long id);

    @Select("SELECT * FROM RC_COMPANY WHERE OWNER_ID=NVL(#{owner,jdbcType=NUMERIC},OWNER_ID) ORDER BY ID DESC")
    IPage<Company> companies(IPage<Company> page, @Param("owner") Long owner);

    @Update("UPDATE RC_COMPANY SET STATE=#{state} WHERE ID=#{id} AND STATE='PENDING'")
    int reviewCompany(long id, String state);

    @Update("""
        UPDATE RC_COMPANY SET COMPANY_NAME=#{name}, CREDIT_CODE=#{creditCode}, STATE='PENDING'
        WHERE ID=#{id} AND STATE='REJECTED'
        """)
    int resubmit(long id, String name, String creditCode);

    @Insert("""
        INSERT INTO RC_JOB(ID,COMPANY_ID,TITLE,CITY,DETAILS,SKILLS)
        VALUES(#{id},#{companyId},#{title},#{city},#{details},#{skills})
        """)
    void insertJob(Job job);

    @Update("""
        UPDATE RC_JOB SET TITLE=#{title}, CITY=#{city}, DETAILS=#{details}, SKILLS=#{skills}, STATE='PENDING'
        WHERE ID=#{id} AND STATE='REJECTED'
        """)
    int resubmitJob(Job job);

    String JOB = """
        SELECT j.ID,j.COMPANY_ID,c.COMPANY_NAME,j.TITLE,j.CITY,j.DETAILS,j.SKILLS,j.STATE
        FROM RC_JOB j JOIN RC_COMPANY c ON j.COMPANY_ID=c.ID
        """;

    @Select(JOB + """
        WHERE (#{scope}='ADMIN' OR (#{scope}='MINE' AND c.OWNER_ID=#{uid})
               OR (#{scope}='OPEN' AND j.STATE='APPROVED'))
          AND (#{keyword} IS NULL OR INSTR(LOWER(j.TITLE || ' ' || j.CITY || ' ' || c.COMPANY_NAME),LOWER(#{keyword}))>0
               OR INSTR(LOWER(j.SKILLS),LOWER(#{keyword}))>0)
        ORDER BY j.ID DESC
        """)
    IPage<Job> jobs(IPage<Job> page, @Param("scope") String scope, @Param("uid") long uid,
                    @Param("keyword") String keyword);

    @Select(JOB + " WHERE j.ID=#{id}")
    Job job(long id);

    @Select("SELECT STATE FROM RC_JOB WHERE ID=#{id} FOR UPDATE")
    String lockState(long id);

    @Update("UPDATE RC_JOB SET STATE=#{state} WHERE ID=#{id} AND STATE=#{previous}")
    int updateJob(long id, String previous, String state);

    @Insert("""
        INSERT INTO RC_RESUME(ID,SEEKER_ID,BODY,SKILLS,EDUCATION)
        VALUES(#{id},#{seekerId},#{body,jdbcType=CLOB},#{skills,jdbcType=VARCHAR},#{education,jdbcType=VARCHAR})
        """)
    void insertResume(Resume resume);

    @Select("SELECT * FROM RC_RESUME WHERE ID=#{id} AND SEEKER_ID=#{uid}")
    Resume resume(long id, long uid);

    @Select("SELECT ID FROM RC_RESUME WHERE SEEKER_ID=#{uid} ORDER BY ID DESC")
    IPage<Long> resumes(IPage<Long> page, @Param("uid") long uid);

    @Select("""
        SELECT r.* FROM RC_RESUME r JOIN RC_DELIVERY d ON d.RESUME_ID=r.ID
        JOIN RC_JOB j ON j.ID=d.JOB_ID JOIN RC_COMPANY c ON c.ID=j.COMPANY_ID
        WHERE d.ID=#{id} AND c.OWNER_ID=#{uid}
        """)
    Resume submittedResume(long id, long uid);

    @Insert("""
        INSERT INTO RC_DELIVERY(ID,JOB_ID,SEEKER_ID,RESUME_ID,SCORE)
        VALUES(#{id},#{jobId},#{uid},#{resumeId},#{score})
        """)
    void apply(long id, long jobId, long uid, long resumeId, int score);

    String DELIVERY = """
        SELECT d.ID,d.JOB_ID,j.TITLE,d.RESUME_ID,d.SEEKER_ID,d.SCORE,d.STATE,d.APPLIED_AT,i.STARTS_AT,i.PLACE
        FROM RC_DELIVERY d JOIN RC_JOB j ON j.ID=d.JOB_ID JOIN RC_COMPANY c ON c.ID=j.COMPANY_ID
        LEFT JOIN RC_INTERVIEW i ON i.DELIVERY_ID=d.ID
        """;

    @Select(DELIVERY + " WHERE d.ID=#{id} AND c.OWNER_ID=#{uid}")
    Delivery received(long id, long uid);

    @Select(DELIVERY + """
        WHERE (#{side}='IN' AND c.OWNER_ID=#{uid}) OR (#{side}='OUT' AND d.SEEKER_ID=#{uid})
        ORDER BY d.ID DESC
        """)
    IPage<Delivery> deliveries(IPage<Delivery> page, @Param("side") String side, @Param("uid") long uid);

    @Update("UPDATE RC_DELIVERY SET STATE=#{state} WHERE ID=#{id} AND STATE=#{previous}")
    int move(long id, String previous, String state);

    @Insert("INSERT INTO RC_INTERVIEW(DELIVERY_ID,STARTS_AT,PLACE) VALUES(#{id},#{startsAt},#{place})")
    void interview(long id, LocalDateTime startsAt, String place);

    @Insert("INSERT INTO RC_MESSAGE(ID,USER_ID,CONTENT) VALUES(SEQ_RECRUIT.NEXTVAL,#{uid},#{content})")
    void notifyUser(long uid, String content);

    @Select("SELECT ID,CONTENT,IS_READ,SENT_AT FROM RC_MESSAGE WHERE USER_ID=#{uid} ORDER BY ID DESC")
    IPage<Message> messages(IPage<Message> page, @Param("uid") long uid);

    @Update("UPDATE RC_MESSAGE SET IS_READ=1 WHERE USER_ID=#{uid} AND ID=#{id}")
    int read(long uid, long id);

    @Select("""
        SELECT (SELECT COUNT(*) FROM RC_COMPANY) AS companies,
               (SELECT COUNT(*) FROM RC_JOB) AS jobs,
               (SELECT COUNT(*) FROM RC_DELIVERY) AS deliveries,
               (SELECT COUNT(*) FROM RC_INTERVIEW) AS interviews FROM DUAL
        """)
    Stats stats();
}

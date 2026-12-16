package com.match.recruitment;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.stp.StpUtil;
import com.match.common.*;
import com.match.recruitment.RecruitMapper.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static com.match.common.ApiResponse.ok;
import static com.match.common.PageResult.from;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api")
public class RecruitController {
    private final RecruitMapper db;
    private final ResumeParser parser;

    public RecruitController(RecruitMapper db, ResumeParser parser) {
        this.db = db;
        this.parser = parser;
    }

    public record Registration(@NotBlank @Size(max=100) String name,
                               @NotNull @Pattern(regexp="[0-9A-Z]{18}") String creditCode) {}
    public record Review(@NotNull Boolean approved) {
        String state() { return approved ? "APPROVED" : "REJECTED"; }
    }
    public record Posting(@Positive long companyId, @NotBlank @Size(max=100) String title,
                          @NotBlank @Size(max=50) String city, @NotBlank @Size(max=900) String details,
                          @NotEmpty @Size(max=20) List<@NotBlank @Size(max=38) @Pattern(regexp="[^,，]+") String> skills) {}
    public record TextResume(@NotBlank @Size(max=30000) String text) {}
    public record Application(@Positive long jobId, @Positive long resumeId) {}
    public record Meeting(@Future @NotNull LocalDateTime startsAt, @NotBlank @Size(max=200) String place) {}
    public record Decision(@NotNull Boolean hired) {}

    private long uid() { return StpUtil.getLoginIdAsLong(); }

    private static <T> T found(T value) {
        if (value == null) throw new ResponseStatusException(NOT_FOUND, "记录不存在");
        return value;
    }

    private static void require(boolean valid) {
        if (!valid) throw new ResponseStatusException(CONFLICT, "当前状态不允许此操作");
    }

    @PostMapping("/companies")
    @SaCheckRole("RECRUITER")
    public ApiResponse<Long> register(@Valid @RequestBody Registration request) {
        long id = db.nextId();
        try {
            db.insertCompany(new Company(id, uid(), request.name(), request.creditCode(), "PENDING"));
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(CONFLICT, "企业已申请");
        }
        return ok(id);
    }

    @GetMapping("/companies")
    @SaCheckRole("RECRUITER")
    public ApiResponse<PageResult<Company>> companies(@Valid PageQuery page) {
        return ok(from(db.companies(page.toPage(), uid())));
    }

    @PutMapping("/companies/{id}/resubmit")
    @SaCheckRole("RECRUITER")
    public ApiResponse<Void> resubmit(@PathVariable long id, @Valid @RequestBody Registration request) {
        owned(id);
        try {
            require(db.resubmit(id, request.name(), request.creditCode()) == 1);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(CONFLICT, "企业已申请");
        }
        return ok();
    }

    @GetMapping("/admin/companies")
    @SaCheckRole("ADMIN")
    public ApiResponse<PageResult<Company>> allCompanies(@Valid PageQuery page) {
        return ok(from(db.companies(page.toPage(), null)));
    }

    @PutMapping("/admin/companies/{id}/review")
    @SaCheckRole("ADMIN")
    @Transactional
    public ApiResponse<Void> reviewCompany(@PathVariable long id, @Valid @RequestBody Review review) {
        Company company = found(db.company(id));
        if (company.ownerId() == uid()) throw new ResponseStatusException(FORBIDDEN, "不可自审");
        require(db.reviewCompany(id, review.state()) == 1);
        db.notifyUser(company.ownerId(), company.companyName() + (review.approved() ? "认证通过" : "认证未通过"));
        return ok();
    }

    @PostMapping("/jobs")
    @SaCheckRole("RECRUITER")
    public ApiResponse<Long> post(@Valid @RequestBody Posting p) {
        Company company = owned(p.companyId());
        require("APPROVED".equals(company.state()));
        long id = db.nextId();
        db.insertJob(new Job(id, company.id(), company.companyName(), p.title(), p.city(), p.details(),
                skills(p), "PENDING"));
        return ok(id);
    }

    private String skills(Posting posting) {
        var values = SkillMatcher.normalize(posting.skills());
        if (values.isEmpty() || values.stream().anyMatch(s -> s.length() > 38 || s.contains(",")
                || s.chars().anyMatch(Character::isISOControl))) {
            throw new ResponseStatusException(BAD_REQUEST, "技能格式无效");
        }
        return String.join(",", values);
    }

    @PutMapping("/jobs/{id}/resubmit")
    @SaCheckRole("RECRUITER")
    public ApiResponse<Void> resubmitJob(@PathVariable long id, @Valid @RequestBody Posting p) {
        Job job = found(db.job(id));
        Company company = owned(job.companyId());
        require(company.id() == p.companyId() && "APPROVED".equals(company.state()));
        require(db.resubmitJob(new Job(id, company.id(), company.companyName(), p.title(), p.city(),
                p.details(), skills(p), "PENDING")) == 1);
        return ok();
    }

    private Company owned(long id) {
        Company c = found(db.company(id));
        if (c.ownerId() != uid()) throw new ResponseStatusException(FORBIDDEN, "无权操作此企业");
        return c;
    }

    @PutMapping("/admin/jobs/{id}/review")
    @SaCheckRole("ADMIN")
    @Transactional
    public ApiResponse<Void> reviewJob(@PathVariable long id, @Valid @RequestBody Review review) {
        Job job = found(db.job(id));
        long owner = db.company(job.companyId()).ownerId();
        if (owner == uid()) throw new ResponseStatusException(FORBIDDEN, "不可自审");
        require(db.updateJob(id, "PENDING", review.state()) == 1);
        db.notifyUser(owner, job.title() + (review.approved() ? "审核通过" : "审核未通过"));
        return ok();
    }

    @PutMapping("/jobs/{id}/close")
    @SaCheckRole("RECRUITER")
    public ApiResponse<Void> close(@PathVariable long id) {
        owned(found(db.job(id)).companyId());
        require(db.updateJob(id, "APPROVED", "CLOSED") == 1);
        return ok();
    }

    @GetMapping("/jobs")
    public ApiResponse<PageResult<Job>> jobs(@Valid PageQuery page, @RequestParam(defaultValue="") String keyword) {
        return ok(from(db.jobs(page.toPage(), "OPEN", uid(), keyword.strip())));
    }

    @GetMapping("/jobs/mine")
    @SaCheckRole("RECRUITER")
    public ApiResponse<PageResult<Job>> mine(@Valid PageQuery page) {
        return ok(from(db.jobs(page.toPage(), "MINE", uid(), "")));
    }

    @GetMapping("/admin/jobs")
    @SaCheckRole("ADMIN")
    public ApiResponse<PageResult<Job>> allJobs(@Valid PageQuery page) {
        return ok(from(db.jobs(page.toPage(), "ADMIN", uid(), "")));
    }

    @GetMapping("/jobs/{id}")
    public ApiResponse<Job> detail(@PathVariable long id) {
        Job job = found(db.job(id));
        return ok(found("APPROVED".equals(job.state()) ? job : null));
    }

    @PostMapping("/resumes")
    @SaCheckRole("JOB_SEEKER")
    public ApiResponse<Resume> create(@Valid @RequestBody TextResume request) {
        return save(request.text());
    }

    @PostMapping("/resumes/upload")
    @SaCheckRole("JOB_SEEKER")
    public ApiResponse<Resume> upload(@RequestParam MultipartFile file) {
        return save(parser.extract(file));
    }

    private ApiResponse<Resume> save(String text) {
        Resume resume = parser.parse(db.nextId(), uid(), text);
        db.insertResume(resume);
        return ok(resume);
    }

    @GetMapping("/resumes")
    @SaCheckRole("JOB_SEEKER")
    public ApiResponse<PageResult<Long>> resumes(@Valid PageQuery page) {
        return ok(from(db.resumes(page.toPage(), uid())));
    }

    @GetMapping("/resumes/{id}")
    @SaCheckRole("JOB_SEEKER")
    public ApiResponse<Resume> resume(@PathVariable long id) {
        return ok(found(db.resume(id, uid())));
    }

    @PostMapping("/matches")
    @SaCheckRole("JOB_SEEKER")
    public ApiResponse<SkillMatcher.Match> match(@Valid @RequestBody Application a) {
        Job job = found(db.job(a.jobId()));
        require("APPROVED".equals(job.state()));
        return ok(score(job, a.resumeId()));
    }

    private SkillMatcher.Match score(Job job, long resumeId) {
        return SkillMatcher.match(job.skills(), found(db.resume(resumeId, uid())).body());
    }

    @PostMapping("/deliveries")
    @SaCheckRole("JOB_SEEKER")
    @Transactional
    public ApiResponse<Long> apply(@Valid @RequestBody Application a) {
        require("APPROVED".equals(found(db.lockState(a.jobId()))));
        Job job = found(db.job(a.jobId()));
        int score = score(job, a.resumeId()).score();
        long id = db.nextId();
        try {
            db.apply(id, a.jobId(), uid(), a.resumeId(), score);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(CONFLICT, "已投递该职位");
        }
        db.notifyUser(db.company(job.companyId()).ownerId(), job.title() + "收到新投递 #" + id);
        return ok(id);
    }

    @GetMapping("/deliveries")
    @SaCheckRole("JOB_SEEKER")
    public ApiResponse<PageResult<Delivery>> sent(@Valid PageQuery page) {
        return ok(from(db.deliveries(page.toPage(), "OUT", uid())));
    }

    @GetMapping("/deliveries/received")
    @SaCheckRole("RECRUITER")
    public ApiResponse<PageResult<Delivery>> received(@Valid PageQuery page) {
        return ok(from(db.deliveries(page.toPage(), "IN", uid())));
    }

    @GetMapping("/deliveries/{id}/resume")
    @SaCheckRole("RECRUITER")
    public ApiResponse<Resume> submitted(@PathVariable long id) {
        return ok(found(db.submittedResume(id, uid())));
    }

    @GetMapping("/deliveries/{id}/match")
    @SaCheckRole("RECRUITER")
    public ApiResponse<SkillMatcher.Match> breakdown(@PathVariable long id) {
        Delivery d = found(db.received(id, uid()));
        Resume resume = found(db.submittedResume(id, uid()));
        return ok(SkillMatcher.match(found(db.job(d.jobId())).skills(), resume.body()));
    }

    @PostMapping("/deliveries/{id}/interview")
    @SaCheckRole("RECRUITER")
    @Transactional
    public ApiResponse<Void> interview(@PathVariable long id, @Valid @RequestBody Meeting m) {
        Delivery d = found(db.received(id, uid()));
        require(db.move(id, "SUBMITTED", "INTERVIEW") == 1);
        db.interview(id, m.startsAt(), m.place());
        db.notifyUser(d.seekerId(), d.title() + "面试安排：" + m.startsAt() + " " + m.place());
        return ok();
    }

    @PutMapping("/deliveries/{id}/decision")
    @SaCheckRole("RECRUITER")
    @Transactional
    public ApiResponse<Void> decide(@PathVariable long id, @Valid @RequestBody Decision decision) {
        Delivery d = found(db.received(id, uid()));
        require("INTERVIEW".equals(d.state()) || (!decision.hired() && "SUBMITTED".equals(d.state())));
        require(db.move(id, d.state(), decision.hired() ? "HIRED" : "REJECTED") == 1);
        db.notifyUser(d.seekerId(), d.title() + (decision.hired() ? "已录用" : "未通过"));
        return ok();
    }

    @GetMapping("/messages")
    public ApiResponse<PageResult<Message>> messages(@Valid PageQuery page) {
        return ok(from(db.messages(page.toPage(), uid())));
    }

    @PutMapping("/messages/{id}/read")
    public ApiResponse<Void> read(@PathVariable long id) {
        if (db.read(uid(), id) != 1) throw new ResponseStatusException(NOT_FOUND, "消息不存在");
        return ok();
    }

    @GetMapping("/admin/recruitment/stats")
    @SaCheckRole("ADMIN")
    public ApiResponse<Stats> stats() { return ok(db.stats()); }
}

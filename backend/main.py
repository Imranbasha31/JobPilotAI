"""
JobPilot AI - Backend API
FastAPI backend for job search, application automation, and AI scoring
"""

from fastapi import FastAPI, HTTPException, BackgroundTasks
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from typing import List, Optional, Dict, Any
import asyncio
import uuid
from datetime import datetime
import json
import logging

# Configure logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = FastAPI(
    title="JobPilot AI Backend",
    description="Backend API for JobPilot AI - Automated Job Application Agent",
    version="1.0.0"
)

# CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# In-memory storage (replace with Redis/PostgreSQL in production)
jobs_db: Dict[str, dict] = {}
applications_db: Dict[str, dict] = {}
profiles_db: Dict[str, dict] = {}
agent_sessions_db: Dict[str, dict] = {}

# ============================================================================
# MODELS
# ============================================================================

class JobSearchRequest(BaseModel):
    query: str = ""
    location: str = ""
    radius: int = 50
    page: int = 1
    page_size: int = 20
    filters: Optional[dict] = None

class JobSearchFilters(BaseModel):
    salary_min: int = 0
    salary_max: int = 0
    job_type: str = ""
    work_mode: str = ""
    experience_level: str = ""
    posted_within_days: int = 30

class RemoteJob(BaseModel):
    id: str
    title: str
    company: str
    company_logo_url: str = ""
    location: str
    salary_min: int = 0
    salary_max: int = 0
    salary_currency: str = "INR"
    job_type: str = "FULL_TIME"
    work_mode: str = "ON_SITE"
    description: str = ""
    requirements: str = ""
    source: str
    source_url: str
    source_job_id: str
    posted_date: int = 0
    benefits: List[str] = []
    skills: List[str] = []

class JobSearchResponse(BaseModel):
    jobs: List[RemoteJob]
    total_count: int
    page: int
    page_size: int
    has_more: bool

class Profile(BaseModel):
    full_name: str
    target_role: str
    preferred_location: str
    open_to_remote: bool = True
    open_to_hybrid: bool = True
    open_to_on_site: bool = True
    open_to_relocate: bool = True
    education: str
    training: str
    experience_years: int = 0
    relevant_experience_years: int = 0
    availability: str
    skills: List[str] = []
    projects: List[dict] = []
    linkedin_url: str = ""
    github_url: str = ""
    portfolio_url: str = ""
    current_ctc: str = ""
    expected_ctc: str = ""
    notice_period: str = ""
    work_authorization: str = ""
    resume_path: str = ""
    resume_file_name: str = ""
    answers_bank: Dict[str, str] = {}
    agent_settings: Dict[str, Any] = {}

class Application(BaseModel):
    id: str
    job_id: str
    job_title: str
    company: str
    company_logo_url: str = ""
    location: str
    salary: str = ""
    source: str
    source_url: str = ""
    source_job_id: str = ""
    status: str = "APPLIED"
    applied_date: int
    interview_date: int = 0
    interview_details: str = ""
    resume_used: str = ""
    cover_letter_used: str = ""
    match_score: int = 0
    workday_job_id: str = ""
    notes: str = ""
    last_updated: int

class AutoApplyConfig(BaseModel):
    max_applications: int = 30
    keywords: List[str] = []
    locations: List[str] = []
    min_match_score: int = 70
    enabled_sources: List[str] = []
    auto_mode: bool = True

class AgentLog(BaseModel):
    id: str
    session_id: str
    timestamp: int
    action: str
    details: str
    status: str
    job_id: str = ""
    url: str = ""
    screenshot_path: str = ""

class NimChatRequest(BaseModel):
    model: str = "meta/llama-3.1-8b-instruct"
    messages: List[Dict[str, str]]
    temperature: float = 0.3
    max_tokens: int = 2048
    top_p: float = 0.9
    stream: bool = False

# ============================================================================
# MOCK DATA GENERATORS
# ============================================================================

def generate_mock_jobs(query: str, location: str, source: str) -> List[RemoteJob]:
    """Generate mock job data for development"""
    companies = {
        "naukri": ["TCS", "Infosys", "Wipro", "Cognizant", "Tech Mahindra", "HCL"],
        "indeed": ["Google", "Microsoft", "Amazon", "Flipkart", "Swiggy", "Zomato"],
        "linkedin": ["Accenture", "Capgemini", "Deloitte", "EY", "KPMG", "PwC"],
        "workday": ["IBM", "Oracle", "SAP", "Salesforce", "ServiceNow", "Workday"],
        "foundit": ["L&T", "Mphasis", "Mindtree", "Persistent", "Coforge", "Birlasoft"]
    }
    
    locations = ["Chennai", "Bangalore", "Hyderabad", "Pune", "Mumbai", "Delhi", "Remote"]
    work_modes = ["REMOTE", "HYBRID", "ON_SITE"]
    
    jobs = []
    company_list = companies.get(source, companies["naukri"])
    
    for i in range(10):
        company = company_list[i % len(company_list)]
        job_location = locations[i % len(locations)]
        work_mode = work_modes[i % len(work_modes)]
        
        job = RemoteJob(
            id=f"{source}_{uuid.uuid4().hex[:8]}",
            title=f"{query} - {company}",
            company=company,
            company_logo_url=f"https://logo.clearbit.com/{company.lower()}.com",
            location=f"{job_location}, India",
            salary_min=300000 + (i * 50000),
            salary_max=600000 + (i * 100000),
            salary_currency="INR",
            job_type="FULL_TIME",
            work_mode=work_mode,
            description=f"We are looking for a {query} with experience in Java, Spring Boot, and cloud technologies...",
            requirements="Java, Spring Boot, Hibernate, SQL, REST APIs, Microservices, Docker, Kubernetes",
            source=source,
            source_url=f"https://{source}.com/jobs/{uuid.uuid4().hex[:8]}",
            source_job_id=f"{source}_{i}",
            posted_date=int(datetime.now().timestamp() * 1000) - (i * 86400000),
            skills=["Java", "Spring Boot", "Hibernate", "SQL", "REST APIs", "Microservices", "Docker", "Kubernetes"]
        )
        jobs.append(job)
    
    return jobs

# ============================================================================
# API ENDPOINTS
# ============================================================================

@app.get("/")
async def root():
    return {"message": "JobPilot AI Backend API", "version": "1.0.0"}

@app.get("/health")
async def health_check():
    return {"status": "healthy", "timestamp": datetime.now().isoformat()}

# ---- Job Search ----
@app.post("/api/jobs/search", response_model=JobSearchResponse)
async def search_jobs(request: JobSearchRequest):
    """Search for jobs across multiple sources"""
    all_jobs = []
    sources = ["naukri", "indeed", "linkedin", "workday", "foundit"]
    
    for source in sources:
        jobs = generate_mock_jobs(request.query or "Java Developer", request.location, source)
        all_jobs.extend(jobs)
    
    # Apply filters
    if request.filters:
        filters = request.filters
        if filters.get("salary_min"):
            all_jobs = [j for j in all_jobs if j.salary_max >= filters["salary_min"]]
        if filters.get("work_mode"):
            all_jobs = [j for j in all_jobs if j.work_mode == filters["work_mode"]]
    
    # Pagination
    start = (request.page - 1) * request.page_size
    end = start + request.page_size
    paginated_jobs = all_jobs[start:end]
    
    # Store in DB
    for job in paginated_jobs:
        jobs_db[job.id] = job.dict()
    
    return JobSearchResponse(
        jobs=paginated_jobs,
        total_count=len(all_jobs),
        page=request.page,
        page_size=request.page_size,
        has_more=end < len(all_jobs)
    )

@app.get("/api/jobs/{job_id}")
async def get_job(job_id: str):
    """Get job details by ID"""
    if job_id in jobs_db:
        return jobs_db[job_id]
    
    # Try to find by source_job_id
    for job in jobs_db.values():
        if job.get("source_job_id") == job_id:
            return job
    
    raise HTTPException(status_code=404, detail="Job not found")

@app.get("/api/jobs/sources")
async def get_sources():
    return ["naukri", "indeed", "linkedin", "workday", "foundit", "glassdoor"]

# ---- Profile Management ----
@app.post("/api/profile")
async def save_profile(profile: Profile):
    """Save user profile"""
    profile_id = "default"  # Single user for now
    profiles_db[profile_id] = profile.dict()
    return {"message": "Profile saved", "profile_id": profile_id}

@app.get("/api/profile")
async def get_profile():
    """Get user profile"""
    profile_id = "default"
    if profile_id in profiles_db:
        return profiles_db[profile_id]
    
    # Return default profile
    return {
        "full_name": "Imran Basha",
        "target_role": "Java Backend / Full Stack Developer - Fresher",
        "preferred_location": "Chennai, India",
        "open_to_remote": True,
        "open_to_hybrid": True,
        "open_to_on_site": True,
        "open_to_relocate": True,
        "education": "B.Sc Computer Science, 2026",
        "training": "QSpiders Chennai, 6-8 months Software Developer Training",
        "experience_years": 0,
        "relevant_experience_years": 1,
        "availability": "Immediate Joiner, Full-time",
        "skills": [
            "Java", "Spring Boot", "Hibernate ORM", "JDBC", "REST APIs",
            "Microservices", "SQL", "MySQL", "MongoDB", "Microsoft Azure",
            "Docker", "Kubernetes", "Postman", "JUnit", "API Testing",
            "Manual Testing", "Debugging", "Git", "GitHub", "OOP", "MVC",
            "SDLC", "Agile", "DSA"
        ],
        "projects": [{
            "name": "ApprovIQ - Digital Leave Approval System",
            "description": "Spring Boot MVC application with role-based access control, 50+ Postman tests, 8 defects fixed",
            "technologies": ["Spring Boot", "MVC", "Postman", "JUnit"],
            "link": ""
        }],
        "linkedin_url": "https://linkedin.com/in/imranbasha021",
        "github_url": "https://github.com/Imranbasha31",
        "portfolio_url": "https://imran-basha-dev-portfolio.vercel.app",
        "current_ctc": "1 LPA",
        "expected_ctc": "4 LPA",
        "notice_period": "Immediate",
        "work_authorization": "Authorized to work in India, No sponsorship required",
        "resume_path": "",
        "resume_file_name": "",
        "answers_bank": {
            "why_this_company": "I'm passionate about building scalable backend systems and your company's mission aligns with my career goals.",
            "strength": "Quick learner with strong problem-solving skills, expertise in Java/Spring Boot ecosystem, and hands-on experience with cloud technologies.",
            "relocation": "Open to relocation anywhere in India. Immediate joiner with no notice period.",
            "notice_period": "Immediate - currently available to join.",
            "expected_salary": "4 LPA, negotiable based on role and responsibilities.",
            "availability": "Available for immediate joining. Open to full-time, hybrid, or remote positions."
        },
        "agent_settings": {
            "daily_limit": 30,
            "max_per_site": 10,
            "min_match_score": 70,
            "auto_mode": True,
            "ask_me_mode": False,
            "enabled_sites": ["naukri", "indeed", "linkedin", "workday", "glassdoor", "foundit"],
            "headless_mode": True,
            "delay_between_applications": 5000,
            "max_retries": 3
        }
    }

# ---- Applications ----
@app.post("/api/applications")
async def create_application(application: Application):
    """Record a job application"""
    applications_db[application.id] = application.dict()
    return {"message": "Application recorded", "application_id": application.id}

@app.get("/api/applications")
async def get_applications(status: Optional[str] = None):
    """Get all applications"""
    apps = list(applications_db.values())
    if status:
        apps = [a for a in apps if a.get("status") == status]
    return apps

@app.get("/api/applications/stats")
async def get_application_stats():
    """Get application statistics"""
    apps = list(applications_db.values())
    return {
        "applied": len([a for a in apps if a.get("status") == "APPLIED"]),
        "interview": len([a for a in apps if a.get("status") == "INTERVIEW"]),
        "rejected": len([a for a in apps if a.get("status") == "REJECTED"]),
        "pending": len([a for a in apps if a.get("status") == "PENDING"]),
        "total": len(apps)
    }

@app.patch("/api/applications/{app_id}/status")
async def update_application_status(app_id: str, status: str, interview_date: int = 0, interview_details: str = ""):
    """Update application status"""
    if app_id in applications_db:
        applications_db[app_id]["status"] = status
        applications_db[app_id]["interview_date"] = interview_date
        applications_db[app_id]["interview_details"] = interview_details
        applications_db[app_id]["last_updated"] = int(datetime.now().timestamp() * 1000)
        return {"message": "Status updated"}
    raise HTTPException(status_code=404, detail="Application not found")

# ---- AI Scoring ----
@app.post("/api/ai/score-match")
async def score_job_match(job: dict, profile: dict):
    """Score job match using AI"""
    # Simple scoring algorithm (replace with NIM API call)
    score = 0
    
    # Skill match
    job_skills = set((job.get("requirements", "") + " " + job.get("description", "")).lower().split())
    profile_skills = set([s.lower() for s in profile.get("skills", [])])
    matching = job_skills.intersection(profile_skills)
    skill_score = min(40, int(len(matching) / max(1, len(job_skills)) * 40))
    score += skill_score
    
    # Location match
    job_location = job.get("location", "").lower()
    pref_location = profile.get("preferred_location", "").lower()
    work_mode = job.get("work_mode", "").upper()
    
    if work_mode == "REMOTE" and profile.get("open_to_remote"):
        score += 20
    elif work_mode == "HYBRID" and profile.get("open_to_hybrid"):
        score += 20
    elif work_mode == "ON_SITE" and profile.get("open_to_on_site"):
        score += 20
    elif pref_location in job_location:
        score += 15
    elif profile.get("open_to_relocate"):
        score += 10
    else:
        score += 5
    
    # Experience match
    exp_years = profile.get("experience_years", 0)
    job_title = job.get("title", "").lower()
    if "junior" in job_title or "fresher" in job_title:
        score += 20
    elif "senior" in job_title and exp_years >= 3:
        score += 20
    elif "lead" in job_title and exp_years >= 5:
        score += 20
    else:
        score += 15
    
    # Salary match
    expected = profile.get("expected_ctc", "").replace("LPA", "").replace("L", "").strip()
    try:
        expected_lpa = float(expected) if expected else 4.0
        job_max_lpa = job.get("salary_max", 0) / 100000
        if job_max_lpa >= expected_lpa * 0.8:
            score += 10
        else:
            score += 5
    except:
        score += 5
    
    # Work mode preference
    if work_mode == "REMOTE" and profile.get("open_to_remote"):
        score += 10
    elif work_mode == "HYBRID" and profile.get("open_to_hybrid"):
        score += 10
    elif work_mode == "ON_SITE" and profile.get("open_to_on_site"):
        score += 10
    else:
        score += 5
    
    return {"score": min(100, max(0, score))}

# ---- Resume Parsing ----
import pdfplumber
import io
import base64

@app.post("/api/resume/parse")
async def parse_resume(file: bytes = None, file_base64: str = None, file_name: str = "resume.pdf"):
    """Parse resume PDF and extract text (first 4000 chars for NIM)"""
    try:
        # Get file content
        if file_base64:
            file_content = base64.b64decode(file_base64)
        elif file:
            file_content = file
        else:
            raise HTTPException(status_code=400, detail="No file provided")
        
        # Parse with pdfplumber
        text = ""
        with pdfplumber.open(io.BytesIO(file_content)) as pdf:
            for page in pdf.pages:
                page_text = page.extract_text()
                if page_text:
                    text += page_text + "\n"
        
        # Fallback to PyPDF2 if pdfplumber fails
        if not text.strip():
            import PyPDF2
            reader = PyPDF2.PdfReader(io.BytesIO(file_content))
            for page in reader.pages:
                page_text = page.extract_text()
                if page_text:
                    text += page_text + "\n"
        
        # Clean text
        text = text.strip()
        
        # Return first 4000 chars for NIM API
        extracted_text = text[:4000]
        
        return {
            "text": extracted_text,
            "full_length": len(text),
            "truncated": len(text) > 4000,
            "file_name": file_name
        }
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Resume parsing failed: {str(e)}")

# ---- Clean HTML Extraction for NIM ----
from bs4 import BeautifulSoup

@app.post("/api/html/clean")
async def clean_html_for_nim(html: str, max_chars: int = 6000):
    """Extract only relevant elements for AI: form, button, input, select + visible text"""
    try:
        soup = BeautifulSoup(html, 'html.parser')
        
        # Remove unwanted tags
        for tag in soup(['script', 'style', 'svg', 'noscript', 'iframe', 'link', 'meta', 'header', 'footer', 'nav']):
            tag.decompose()
        
        # Extract relevant elements
        forms = []
        for form in soup.find_all('form'):
            forms.append({
                'action': form.get('action', ''),
                'method': form.get('method', ''),
                'inputs': []
            })
            for inp in form.find_all(['input', 'select', 'textarea', 'button']):
                forms[-1]['inputs'].append({
                    'type': inp.get('type', inp.name),
                    'name': inp.get('name', ''),
                    'id': inp.get('id', ''),
                    'placeholder': inp.get('placeholder', ''),
                    'label': inp.get('aria-label', '') or (soup.find('label', {'for': inp.get('id', '')}).get_text() if inp.get('id') and soup.find('label', {'for': inp.get('id')}) else ''),
                    'required': inp.get('required') is not None,
                    'options': [opt.get_text() for opt in inp.find_all('option')] if inp.name == 'select' else None
                })
        
        # Get buttons outside forms
        buttons = []
        for btn in soup.find_all(['button', 'a', 'input']):
            if btn.get('type') in ['button', 'submit', 'reset'] or btn.name == 'a' or btn.get('role') == 'button':
                text = btn.get_text(strip=True)
                if text and len(text) < 80:
                    buttons.append(text)
        
        # Get headings
        headings = []
        for h in soup.find_all(['h1', 'h2', 'h3']):
            text = h.get_text(strip=True)
            if text:
                headings.append(text)
        
        result = {
            'title': soup.title.string if soup.title else '',
            'url': '',
            'forms': forms,
            'buttons': buttons[:20],
            'headings': headings[:10]
        }
        
        import json
        json_str = json.dumps(result)
        if len(json_str) > max_chars:
            json_str = json_str[:max_chars] + '"...truncated"}'
        
        return {"clean_html": json_str}
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"HTML cleaning failed: {str(e)}")

# ---- NVIDIA NIM Proxy ----
@app.post("/api/nim/chat")
async def nim_chat(request: NimChatRequest):
    """Proxy to NVIDIA NIM API"""
    # In production, forward to https://integrate.api.nvidia.com/v1/chat/completions
    # For now, return mock response
    return {
        "id": f"chatcmpl-{uuid.uuid4().hex[:8]}",
        "object": "chat.completion",
        "created": int(datetime.now().timestamp()),
        "model": request.model,
        "choices": [{
            "index": 0,
            "message": {
                "role": "assistant",
                "content": "This is a mock response from NVIDIA NIM API. In production, this would call the actual NIM endpoint."
            },
            "finish_reason": "stop"
        }],
        "usage": {
            "prompt_tokens": 100,
            "completion_tokens": 50,
            "total_tokens": 150
        }
    }

# ---- Auto Apply ----
@app.post("/api/agent/auto-apply")
async def start_auto_apply(config: AutoApplyConfig, background_tasks: BackgroundTasks):
    """Start auto-apply process"""
    session_id = f"session_{uuid.uuid4().hex[:8]}"
    
    # Store session
    agent_sessions_db[session_id] = {
        "id": session_id,
        "config": config.dict(),
        "status": "running",
        "started_at": int(datetime.now().timestamp() * 1000),
        "applied": 0,
        "failed": 0,
        "logs": []
    }
    
    # Run in background
    background_tasks.add_task(run_auto_apply, session_id, config)
    
    return {"session_id": session_id, "status": "started"}

async def run_auto_apply(session_id: str, config: AutoApplyConfig):
    """Background task for auto-apply"""
    session = agent_sessions_db[session_id]
    profile = profiles_db.get("default", {})
    
    try:
        # Search for jobs
        for source in config.enabled_sources:
            if session["applied"] >= config.max_applications:
                break
            
            # Search jobs
            search_request = JobSearchRequest(
                query=" ".join(config.keywords[:3]),
                location=config.locations[0] if config.locations else "",
                page_size=20
            )
            
            # This would call the actual job search
            # For now, simulate
            await asyncio.sleep(1)
            
            # Log
            session["logs"].append({
                "timestamp": int(datetime.now().timestamp() * 1000),
                "action": "SEARCH_COMPLETED",
                "details": f"Found jobs on {source}",
                "status": "INFO"
            })
            
            # Simulate applications
            for i in range(min(config.max_applications - session["applied"], 3)):
                await asyncio.sleep(0.5)
                success = True  # Simulate
                
                if success:
                    session["applied"] += 1
                    session["logs"].append({
                        "timestamp": int(datetime.now().timestamp() * 1000),
                        "action": "APPLY_SUCCESS",
                        "details": f"Applied to job {i+1} on {source}",
                        "status": "SUCCESS"
                    })
                else:
                    session["failed"] += 1
                    session["logs"].append({
                        "timestamp": int(datetime.now().timestamp() * 1000),
                        "action": "APPLY_FAILED",
                        "details": f"Failed to apply to job {i+1} on {source}",
                        "status": "ERROR"
                    })
        
        session["status"] = "completed"
        session["completed_at"] = int(datetime.now().timestamp() * 1000)
        
    except Exception as e:
        session["status"] = "error"
        session["error"] = str(e)
        logger.error(f"Auto-apply error: {e}")

@app.get("/api/agent/session/{session_id}")
async def get_agent_session(session_id: str):
    """Get agent session status"""
    if session_id in agent_sessions_db:
        return agent_sessions_db[session_id]
    raise HTTPException(status_code=404, detail="Session not found")

@app.get("/api/agent/logs")
async def get_agent_logs(session_id: Optional[str] = None, limit: int = 50):
    """Get agent logs"""
    if session_id and session_id in agent_sessions_db:
        logs = agent_sessions_db[session_id].get("logs", [])
        return logs[-limit:]
    
    # Return all recent logs
    all_logs = []
    for session in agent_sessions_db.values():
        all_logs.extend(session.get("logs", []))
    
    all_logs.sort(key=lambda x: x.get("timestamp", 0), reverse=True)
    return all_logs[:limit]

# ============================================================================
# MAIN
# ============================================================================

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
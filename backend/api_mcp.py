#!/usr/bin/env python3
"""
Backend API Server (FastAPI) - HTTP-based MCP Architecture
Connects to HTTP MCP servers for research, eBay, and Amazon
Includes User Authentication and SQLite Persistence
"""

import os
import sys

# Configure stdout to use utf-8 to prevent UnicodeEncodeError on Windows
if sys.stdout and hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8')

import uvicorn
import httpx
from datetime import datetime, timedelta

from fastapi import FastAPI, Depends, HTTPException, status, File, UploadFile
from fastapi.responses import Response
from fastapi.middleware.cors import CORSMiddleware
from fastapi.security import OAuth2PasswordRequestForm
from pydantic import BaseModel
from typing import List, Dict, Optional, Any
from openai import OpenAI
from sqlalchemy.orm import Session

# Load API Keys
from dotenv import load_dotenv
from pathlib import Path
load_dotenv(Path(__file__).resolve().parent.parent / ".env")

# Import Auth & DB
import models
import auth
from notifications import send_email_report
from database import engine, get_db
from embeddings import EmbeddingService
from a2ui_models import A2UIMessage, Card, ListComponent, Image, Button, Text, Box
from a2ui_models import A2UIMessage, Card, ListComponent, Image, Button, Text, Box

# Create Tables
models.Base.metadata.create_all(bind=engine)

OPENROUTER_API_KEY = os.environ.get("MAIN_AGENT_API_KEY") or os.environ.get("OPENROUTER_API_KEY")

# MCP Server URLs
RESEARCH_AGENT_URL = "http://127.0.0.1:8001"
EBAY_AGENT_URL = "http://127.0.0.1:8002"
AMAZON_AGENT_URL = "http://127.0.0.1:8003"

# Initialize FastAPI
app = FastAPI()

# Add CORS Middleware
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Initialize OpenRouter AI
print("Initializing OpenRouter AI for main agent...")
ai_client = OpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=OPENROUTER_API_KEY,
    default_headers={
        "HTTP-Referer": "http://localhost",
        "X-Title": "Shopping-Assistant-MCP"
    },
)

# HTTP client for MCP servers
http_client = httpx.AsyncClient(timeout=30.0)

# Initialize RAG Embedding Service
print("Initializing RAG Embedding Service...")
try:
    embedding_service = EmbeddingService()
    print("✓ RAG Embedding Service ready")
except Exception as e:
    print(f"⚠️  RAG Embedding Service failed to initialize: {e}")
    embedding_service = None



# --- Request/Response Models ---

class UserCreate(BaseModel):
    username: str
    password: str
    email: Optional[str] = None
    phone_number: Optional[str] = None

class Token(BaseModel):
    access_token: str
    token_type: str

class ChatRequest(BaseModel):
    message: str
    conversation_id: Optional[int] = None
    history: List[Dict[str, Any]]
    image_data: Optional[str] = None  # Base64-encoded image

class ChatResponse(BaseModel):
    type: str
    message: str
    conversation_id: int
    history: List[Dict[str, Any]]
    results: Optional[Dict] = None
    a2ui_content: Optional[A2UIMessage] = None

    image_data: Optional[str] = None  # Echo back image if sent

class ConversationResponse(BaseModel):
    id: int
    title: str
    created_at: datetime

class ShareRequest(BaseModel):
    method: str
    results: Dict[str, Any]

class WishlistItemInfo(BaseModel):
    title: str
    price: Optional[str] = None
    image_url: Optional[str] = None
    url: str
    source: str

class WishlistResponse(BaseModel):
    id: int
    title: str
    price: Optional[str] = None
    image_url: Optional[str] = None
    url: str
    source: str
    saved_at: datetime

# --- Auth Endpoints ---

@app.post("/register", response_model=Token)
async def register(user: UserCreate, db: Session = Depends(get_db)):
    db_user = db.query(models.User).filter(models.User.username == user.username).first()
    if db_user:
        raise HTTPException(status_code=400, detail="Username already registered")
    
    # Validate password strength
    auth.validate_password_strength(user.password)
    
    hashed_password = auth.get_password_hash(user.password)
    db_user = models.User(
        username=user.username, 
        email=user.email,
        phone_number=user.phone_number,
        hashed_password=hashed_password
    )
    db.add(db_user)
    db.commit()
    db.refresh(db_user)
    
    access_token_expires = timedelta(minutes=auth.ACCESS_TOKEN_EXPIRE_MINUTES)
    access_token = auth.create_access_token(
        data={"sub": user.username}, expires_delta=access_token_expires
    )
    return {"access_token": access_token, "token_type": "bearer"}

@app.post("/login", response_model=Token)
def login(form_data: OAuth2PasswordRequestForm = Depends(), db: Session = Depends(get_db)):
    user = db.query(models.User).filter(models.User.username == form_data.username).first()
    if not user or not auth.verify_password(form_data.password, user.hashed_password):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Incorrect username or password",
            headers={"WWW-Authenticate": "Bearer"},
        )
    
    access_token = auth.create_access_token(data={"sub": user.username})
    return {"access_token": access_token, "token_type": "bearer"}

# --- Profile Endpoints ---

class ChangePasswordRequest(BaseModel):
    current_password: str
    new_password: str

@app.get("/me")
def get_profile(
    current_user: models.User = Depends(auth.get_current_user)
):
    return {
        "username": current_user.username,
        "email": current_user.email,
        "phone_number": current_user.phone_number
    }

@app.put("/me/password")
def change_password(
    req: ChangePasswordRequest,
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    if not auth.verify_password(req.current_password, current_user.hashed_password):
        raise HTTPException(status_code=400, detail="Current password is incorrect")
    auth.validate_password_strength(req.new_password)
    current_user.hashed_password = auth.get_password_hash(req.new_password)
    db.commit()
    return {"message": "Password updated successfully"}

@app.get("/me/stats")
def get_profile_stats(
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    """Aggregated user statistics for the profile dashboard."""
    # Total conversations
    total_conversations = db.query(models.Conversation).filter(
        models.Conversation.user_id == current_user.id
    ).count()

    # Total searches (messages that have results attached)
    total_searches = db.query(models.Chat).join(models.Conversation).filter(
        models.Conversation.user_id == current_user.id,
        models.Chat.results.isnot(None)
    ).count()

    # Wishlist stats
    wishlist_items = db.query(models.SavedItem).filter(
        models.SavedItem.user_id == current_user.id
    ).all()
    wishlist_count = len(wishlist_items)

    # Favorite platform from wishlist
    source_counts = {}
    for item in wishlist_items:
        src = (item.source or "unknown").lower()
        source_counts[src] = source_counts.get(src, 0) + 1
    favorite_platform = max(source_counts, key=source_counts.get) if source_counts else None

    # Recent search topics (from conversation titles, newest first)
    recent_conversations = db.query(models.Conversation).filter(
        models.Conversation.user_id == current_user.id
    ).order_by(models.Conversation.created_at.desc()).limit(10).all()
    recent_searches = [
        {"title": c.title, "created_at": c.created_at.isoformat() if c.created_at else None}
        for c in recent_conversations
    ]

    # Member since (first conversation date, or fallback)
    first_conversation = db.query(models.Conversation).filter(
        models.Conversation.user_id == current_user.id
    ).order_by(models.Conversation.created_at.asc()).first()
    member_since = first_conversation.created_at.isoformat() if first_conversation and first_conversation.created_at else None

    # Top searched products (extract from chat results)
    result_chats = db.query(models.Chat).join(models.Conversation).filter(
        models.Conversation.user_id == current_user.id,
        models.Chat.results.isnot(None),
        models.Chat.role == "assistant"
    ).order_by(models.Chat.timestamp.desc()).limit(10).all()

    top_products = []
    seen_titles = set()
    for chat in result_chats:
        if chat.results:
            for source_key in ["amazon", "ebay"]:
                for item in (chat.results.get(source_key) or []):
                    title = item.get("title", "")
                    if title and title not in seen_titles:
                        seen_titles.add(title)
                        top_products.append({
                            "title": title[:80],
                            "price": item.get("price"),
                            "source": source_key,
                            "image_url": item.get("image_url"),
                        })
                    if len(top_products) >= 6:
                        break
                if len(top_products) >= 6:
                    break
        if len(top_products) >= 6:
            break

    return {
        "total_conversations": total_conversations,
        "total_searches": total_searches,
        "wishlist_count": wishlist_count,
        "favorite_platform": favorite_platform,
        "source_breakdown": source_counts,
        "recent_searches": recent_searches,
        "top_products": top_products,
        "member_since": member_since,
    }


# --- Preferences Endpoints ---

class PreferencesUpdate(BaseModel):
    device_os: Optional[str] = None
    clothing_size: Optional[str] = None
    shoe_size: Optional[str] = None
    gender: Optional[str] = None
    favorite_color: Optional[str] = None
    condition_preference: Optional[str] = None
    budget_range: Optional[str] = None
    custom_notes: Optional[str] = None
    custom_fields: Optional[List[Dict[str, str]]] = None  # [{"key": "...", "value": "..."}, ...]

PREF_COLUMNS = [
    "device_os", "clothing_size", "shoe_size", "gender",
    "favorite_color", "condition_preference", "budget_range",
    "custom_notes", "custom_fields"
]

@app.get("/me/preferences")
def get_preferences(
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    pref = db.query(models.UserPreference).filter(
        models.UserPreference.user_id == current_user.id
    ).first()
    if not pref:
        return {col: None for col in PREF_COLUMNS}
    return {col: getattr(pref, col, None) for col in PREF_COLUMNS}


@app.put("/me/preferences")
def update_preferences(
    data: PreferencesUpdate,
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    pref = db.query(models.UserPreference).filter(
        models.UserPreference.user_id == current_user.id
    ).first()

    if not pref:
        pref = models.UserPreference(user_id=current_user.id)
        db.add(pref)

    # Update only the fields that were sent
    update_data = data.dict(exclude_unset=True)
    for key, value in update_data.items():
        if hasattr(pref, key):
            setattr(pref, key, value)

    db.commit()
    db.refresh(pref)
    return {col: getattr(pref, col, None) for col in PREF_COLUMNS}


# --- Conversation Endpoints ---

@app.get("/conversations", response_model=List[ConversationResponse])
def get_conversations(
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    conversations = db.query(models.Conversation).filter(
        models.Conversation.user_id == current_user.id
    ).order_by(models.Conversation.created_at.desc()).all()
    return conversations

# --- Helper for A2UI Generation ---

def build_a2ui_from_results(results: Dict) -> Optional[A2UIMessage]:
    if not results:
        return None
        
    ebay_results = results.get("ebay", [])
    amazon_results = results.get("amazon", [])
    
    if not ebay_results and not amazon_results:
        return None
        
    try:
        a2ui_cards = []
        
        def create_card(item, source):
            # Robustly handle potential missing fields
            title = item.get('title') or "Unknown Product"
            price = item.get('price') or "Price not available"
            image_url = item.get('image_url') # FIXED: Was item.get('image')
            item_url = item.get('url') or "#"
            
            return Card(
                type="card",
                title=title[:80] + ("..." if len(title) > 80 else ""),
                subtitle=f"{source} • {price}",
                image=Image(src=image_url, alt=title, height="140px") if image_url else None,
                actions=[
                    Button(
                        label="View Deal", 
                        action_id="view_deal", 
                        variant="primary",
                        payload={"url": item_url}
                    )
                ]
            )

        for item in ebay_results:
            a2ui_cards.append(create_card(item, "eBay"))
        
        for item in amazon_results:
            a2ui_cards.append(create_card(item, "Amazon"))
            
        return A2UIMessage(
            root=ListComponent(
                items=a2ui_cards,
                orientation="vertical"
            )
        )
    except Exception as e:
        print(f"⚠️ Error constructing A2UI message: {e}")
        return None

@app.get("/conversations/{conversation_id}", response_model=List[Dict])
def get_conversation_history(
    conversation_id: int,
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    conversation = db.query(models.Conversation).filter(
        models.Conversation.id == conversation_id,
        models.Conversation.user_id == current_user.id
    ).first()
    
    if not conversation:
        raise HTTPException(status_code=404, detail="Conversation not found")
        
    messages = db.query(models.Chat).filter(
        models.Chat.conversation_id == conversation_id
    ).order_by(models.Chat.timestamp.asc()).all()
    
    # Include results, image_data, and generated A2UI content
    return [
        {
            "role": msg.role, 
            "content": msg.message,
            "results": msg.results if msg.results else None,
            "a2ui_content": build_a2ui_from_results(msg.results) if msg.results else None,
            "image_data": msg.image_data if msg.image_data else None
        } 
        for msg in messages
    ]

@app.delete("/conversations/{conversation_id}")
def delete_conversation(
    conversation_id: int,
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    conversation = db.query(models.Conversation).filter(
        models.Conversation.id == conversation_id,
        models.Conversation.user_id == current_user.id
    ).first()
    
    if not conversation:
        raise HTTPException(status_code=404, detail="Conversation not found")
        
    db.delete(conversation)
    db.commit()
    return {"message": "Conversation deleted"}


# --- Sharing Endpoints ---

@app.post("/share")
def share_results(
    payload: ShareRequest,
    current_user: models.User = Depends(auth.get_current_user)
):
    if payload.method == "email":
        if not current_user.email:
            raise HTTPException(status_code=400, detail="No email associated with this account")
            
        success = send_email_report(current_user.email, payload.results)
        if not success:
            raise HTTPException(status_code=500, detail="Failed to send email")
            
        return {"status": "success", "message": f"Email sent to {current_user.email}"}
        
    raise HTTPException(status_code=400, detail="Unsupported sharing method")

# --- Wishlist Endpoints ---

@app.post("/wishlist", response_model=WishlistResponse)
def add_to_wishlist(
    item: WishlistItemInfo,
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    saved_item = models.SavedItem(
        user_id=current_user.id,
        title=item.title,
        price=item.price,
        image_url=item.image_url,
        url=item.url,
        source=item.source
    )
    db.add(saved_item)
    db.commit()
    db.refresh(saved_item)
    return saved_item

@app.get("/wishlist", response_model=List[WishlistResponse])
def get_wishlist(
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    items = db.query(models.SavedItem).filter(
        models.SavedItem.user_id == current_user.id
    ).order_by(models.SavedItem.saved_at.desc()).all()
    return items

@app.delete("/wishlist/{item_id}")
def remove_from_wishlist(
    item_id: int,
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    saved_item = db.query(models.SavedItem).filter(
        models.SavedItem.id == item_id,
        models.SavedItem.user_id == current_user.id
    ).first()
    if not saved_item:
        raise HTTPException(status_code=404, detail="Item not found")
    
    db.delete(saved_item)
    db.commit()
    return {"message": "Removed from wishlist"}

# --- Chat Endpoint (Protected) ---

@app.post("/chat", response_model=ChatResponse)
async def handle_chat(
    request: ChatRequest, 
    current_user: models.User = Depends(auth.get_current_user),
    db: Session = Depends(get_db)
):
    # Handle Conversation ID
    conversation_id = request.conversation_id
    
    if conversation_id:
        # Verify ownership
        conversation = db.query(models.Conversation).filter(
            models.Conversation.id == conversation_id,
            models.Conversation.user_id == current_user.id
        ).first()
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
    else:
        # Create new conversation
        # Use first few words of message as title, or "New Chat"
        title = "New Chat"
        if request.message:
            title = (request.message[:30] + '..') if len(request.message) > 30 else request.message
            
        conversation = models.Conversation(user_id=current_user.id, title=title)
        db.add(conversation)
        db.commit()
        db.refresh(conversation)
        conversation_id = conversation.id

    # Save User Message to DB
    if request.message or request.image_data:
        user_msg = models.Chat(
            conversation_id=conversation_id, 
            message=request.message or "", 
            role="user",
            image_data=request.image_data
        )
        db.add(user_msg)
        db.commit()
        
        # NOTE: We'll store in Pinecone AFTER getting AI response
        # to avoid retrieving the current message as "past history"

    # Retrieve RAG context from user's past conversations
    rag_context = ""
    if embedding_service and request.message:
        try:
            rag_context = embedding_service.get_user_context(
                user_id=current_user.id,
                username=current_user.username,
                query=request.message,
                top_k=3
            )
            if rag_context:
                print(f"📚 RAG Context retrieved:\n{rag_context}")
        except Exception as e:
            print(f"⚠️  Failed to retrieve RAG context: {e}")

    # System prompt
    current_date = datetime.now().strftime("%B %d, %Y")
    system_prompt = (
        f"You are a helpful search assistant for eBay and Amazon. Today's date is {current_date}. "
        "Your goal is to ask the user 1-2 follow-up questions to get key details "
        "(like model, color, size, condition, storage, or budget) to refine their search. "
        "Once you have enough details to perform a search, you MUST output a single final search query, prefixed exactly with 'FINAL_QUERY:'. "
        "Do NOT apologize or say you cannot provide links. Your ONLY job is to output the FINAL_QUERY when ready to search. "
        "For the FINAL_QUERY, include the product model and storage/size, but you may include color and condition. "
        "It is MANDATORY to include the current date in the FINAL_QUERY so the research agent knows when to check availability. "
        "For example: 'FINAL_QUERY: iPhone 15 Pro Max 256GB blue new on February 16, 2026' or 'FINAL_QUERY: Samsung S24 Ultra 512GB on February 16, 2026'. "
        "IMPORTANT: Your training data regarding product release dates may be outdated. "
        "Do NOT refuse to search for a product just because you think it is unreleased. "
        "Instead, gather the necessary details and generate the 'FINAL_QUERY' so that our "
        "real-time verification agent can check its actual availability. "
        "Let the verification tool be the judge of whether a product exists. "
        "If the user provides an image, analyze it to identify the item "
        "(brand, model, color, condition, material, style). Combine visual details with "
        "the user's text message to generate the most accurate search query. "
        "Describe what you see in the image before asking follow-up questions."
    )
    
    # Enhance system prompt with RAG context if available
    if rag_context:
        system_prompt = (
            f"{system_prompt}\n\n"
            f"=== YOUR MEMORY OF THIS USER ===\n"
            f"{rag_context}\n"
            f"=== END OF MEMORY ===\n\n"
            f"IMPORTANT: The above is YOUR memory of this user's past searches and preferences. "
            f"ONLY reference this memory when it is DIRECTLY relevant to what the user is "
            f"currently asking about. Do NOT bring up unrelated past searches. "
            f"For example, if they are searching for a bag, do NOT mention their past phone searches. "
            f"Only mention past history if it helps refine the CURRENT search "
            f"(e.g., 'Last time you looked for a similar bag in black, want the same color?')."
        )

    # Inject user preferences into system prompt
    user_prefs = db.query(models.UserPreference).filter(
        models.UserPreference.user_id == current_user.id
    ).first()

    if user_prefs:
        pref_lines = []
        if user_prefs.device_os:
            pref_lines.append(f"- Preferred device/OS: {user_prefs.device_os}")
        if user_prefs.clothing_size:
            pref_lines.append(f"- Clothing size: {user_prefs.clothing_size}")
        if user_prefs.shoe_size:
            pref_lines.append(f"- Shoe size: {user_prefs.shoe_size}")
        if user_prefs.gender:
            pref_lines.append(f"- Gender: {user_prefs.gender}")
        if user_prefs.favorite_color:
            pref_lines.append(f"- Favorite color: {user_prefs.favorite_color}")
        if user_prefs.condition_preference:
            pref_lines.append(f"- Condition preference: {user_prefs.condition_preference}")
        if user_prefs.budget_range:
            pref_lines.append(f"- Budget range: {user_prefs.budget_range}")
        if user_prefs.custom_notes:
            pref_lines.append(f"- Notes: {user_prefs.custom_notes}")

        # Include custom user-defined fields
        if user_prefs.custom_fields and isinstance(user_prefs.custom_fields, list):
            for field in user_prefs.custom_fields:
                if isinstance(field, dict) and field.get("key") and field.get("value"):
                    pref_lines.append(f"- {field['key']}: {field['value']}")

        if pref_lines:
            system_prompt += (
                "\n\n=== USER SHOPPING PREFERENCES ===\n"
                + "\n".join(pref_lines) +
                "\n=== END PREFERENCES ===\n\n"
                "IMPORTANT: Use these preferences as DEFAULTS when they are relevant to the "
                "current search. When you use a preference, briefly mention it — for example, "
                "'Based on your preferences, I'll look for new items in size L.' "
                "Do NOT ask the user about details already covered by their preferences "
                "unless they explicitly say something different. If a preference is NOT "
                "relevant to the current search, ignore it silently."
            )
            print(f"📋 User preferences injected: {len(pref_lines)} fields")
    
    welcome_message = f"Greetings {current_user.username}, I will help you find the best deals on eBay and Amazon. What are you looking for today?"
    
    # Handle initial welcome (only for new empty chats)
    if not request.message and not request.history:
        # If it's a new conversation, save the welcome message
        ai_msg_db = models.Chat(
            conversation_id=conversation_id, 
            message=welcome_message, 
            role="assistant"
        )
        db.add(ai_msg_db)
        db.commit()
        
        print("INFO: Sending initial welcome message")
        return ChatResponse(
            type="question",
            message=welcome_message,
            conversation_id=conversation_id,
            history=[
                {"role": "system", "content": system_prompt},
                {"role": "assistant", "content": welcome_message}
            ]
        )

    # Prepare chat history
    chat_history = request.history
    
    # Build the user message content — multimodal if image is present
    if request.image_data:
        # Multimodal message: list of content parts (text + image)
        user_content = []
        if request.message:
            user_content.append({"type": "text", "text": request.message})
        user_content.append({
            "type": "image_url",
            "image_url": {
                "url": f"data:image/jpeg;base64,{request.image_data}"
            }
        })
        chat_history.append({"role": "user", "content": user_content})
    else:
        chat_history.append({"role": "user", "content": request.message})
    
    # Prepend system prompt to ensure AI always knows the context and date
    messages_for_ai = [{"role": "system", "content": system_prompt}] + chat_history
    
    # Call AI
    try:
        response = ai_client.chat.completions.create(
            model="google/gemini-2.5-flash-lite",
            messages=messages_for_ai,
            max_tokens=1024
        )
        ai_message = response.choices[0].message.content.strip()
        print(f"🤖 AI Raw Response: {ai_message}") # DEBUG PRINT
        
    except Exception as e:
        print(f"✗ Error communicating with OpenRouter: {e}")
        return ChatResponse(
            type="question",
            message="Sorry, I had an error connecting to the AI. Please try again.",
            conversation_id=conversation_id,
            history=chat_history
        )

    # Check if it's a final query
    if "FINAL_QUERY:" in ai_message: # More lenient check
        # Extract query even if there's surrounding text (though prompt says ONLY)
        parts = ai_message.split("FINAL_QUERY:")
        final_query = parts[-1].strip()
        
        # Extract base product name for verification (remove color/condition modifiers)
        # This helps avoid false negatives when users specify colors that don't match official names
        import re
        verification_query = final_query
        # Remove common color words and condition words for verification
        color_condition_words = r'\b(black|white|blue|red|green|yellow|orange|purple|pink|gray|grey|silver|gold|rose|titanium|new|used|refurbished|unlocked|sealed)\b'
        verification_query = re.sub(color_condition_words, '', final_query, flags=re.IGNORECASE).strip()
        # Clean up extra spaces
        verification_query = ' '.join(verification_query.split())
        
        # --- Call Research Agent (HTTP) ---
        # The Research Agent NEEDS the date to check availability
        print(f"🔍 Research Agent (HTTP): Verifying '{final_query}'...")
        try:
            research_response = await http_client.post(
                f"{RESEARCH_AGENT_URL}/verify_product",
                json={"product_name": final_query} # Send full query with date
            )
            verification = research_response.json()
            
            # DEBUG: Print full verification output
            import json
            print(f"📋 Research Agent Output:\n{json.dumps(verification, indent=2)}")
            
            release_status = verification.get('release_status', 'unknown')
            print(f"   Release Status: {release_status}")
            
            # Block unreleased products
            if not verification.get('exists') and verification.get('confidence') in ['high', 'medium']:
                print(f"⚠️  Product verification failed: {verification.get('info')}")
                
                if release_status == 'upcoming':
                    message = f"The '{final_query}' hasn't been released yet. {verification.get('info')} Would you like to search for a currently available alternative?"
                elif release_status == 'rumored':
                    message = f"The '{final_query}' is only rumored. {verification.get('info')} Would you like to search anyway, or look for something else?"
                else:
                    message = f"I couldn't find reliable information about '{final_query}'. {verification.get('info')} Would you like to search for something else?"
                
                # Save this user-friendly message to DB instead of FINAL_QUERY
                chat_history.append({"role": "assistant", "content": message})
                ai_msg_db = models.Chat(
                    conversation_id=conversation_id, 
                    message=message, 
                    role="assistant"
                )
                db.add(ai_msg_db)
                db.commit()
                
                return ChatResponse(
                    type="question",
                    message=message,
                    conversation_id=conversation_id,
                    history=chat_history
                )
            else:
                print(f"✓ Product verified: {verification.get('info')}")
        except Exception as e:
            print(f"⚠️  Research agent error: {e}")
        
        # --- Search eBay and Amazon (HTTP) ---
        # Strip the date for commerce sites (they don't need "on February 16, 2026")
        # Regex to remove " on <Month> <Day>, <Year>"
        commerce_query = re.sub(r' on [A-Za-z]+ \d{1,2}, \d{4}', '', final_query, flags=re.IGNORECASE).strip()
        print(f"🔎 Searching eBay and Amazon (HTTP) for: {commerce_query}")
        
        # Search eBay
        ebay_results = []
        try:
            ebay_response = await http_client.post(
                f"{EBAY_AGENT_URL}/search",
                json={"query": commerce_query, "limit": 4}
            )
            ebay_data = ebay_response.json()
            ebay_results = ebay_data.get("results", [])
            print(f"✓ Found {len(ebay_results)} eBay results (HTTP)")
        except Exception as e:
            print(f"⚠️  eBay search error: {e}")
        
        # Search Amazon
        amazon_results = []
        try:
            amazon_response = await http_client.post(
                f"{AMAZON_AGENT_URL}/search",
                json={"query": commerce_query}
            )
            amazon_data = amazon_response.json()
            amazon_results = amazon_data.get("results", [])
            print(f"✓ Found {len(amazon_results)} Amazon results (HTTP)")
        except Exception as e:
            print(f"⚠️  Amazon search error: {e}")

        # Create user-friendly message for results
        results_message = f"Great! I searched both eBay and Amazon for: '{final_query}'"
        results_data = {"ebay": ebay_results, "amazon": amazon_results}

        # --- Generate A2UI Content ---
        a2ui_message = None
        if ebay_results or amazon_results:
            try:
                a2ui_cards = []
                
                def create_card(item, source):
                    # Robustly handle potential missing fields
                    title = item.get('title') or "Unknown Product"
                    price = item.get('price') or "Price not available"
                    image_url = item.get('image_url') # FIXED: Was item.get('image')
                    item_url = item.get('url') or "#"
                    
                    return Card(
                        type="card",
                        title=title[:80] + ("..." if len(title) > 80 else ""),  # Truncate long titles
                        subtitle=f"{source} • {price}",
                        image=Image(src=image_url, alt=title, height="140px") if image_url else None,
                        actions=[
                            Button(
                                label="View Deal", 
                                action_id="view_deal", 
                                variant="primary",
                                payload={"url": item_url}
                            )
                        ]
                    )

                # Add eBay items
                for item in ebay_results:
                    a2ui_cards.append(create_card(item, "eBay"))
                
                # Add Amazon items
                for item in amazon_results:
                    a2ui_cards.append(create_card(item, "Amazon"))
                
                if a2ui_cards:
                    a2ui_message = A2UIMessage(
                        root=ListComponent(
                            items=a2ui_cards,
                            orientation="vertical"
                        )
                    )
            except Exception as e:
                print(f"⚠️ Error constructing A2UI message: {e}")
        
        # Save this message AND results to DB
        chat_history.append({"role": "assistant", "content": results_message})
        ai_msg_db = models.Chat(
            conversation_id=conversation_id, 
            message=results_message, 
            role="assistant",
            results=results_data  # Save results as JSON
        )
        db.add(ai_msg_db)
        db.commit()
        
        # Store AI response in Pinecone for RAG
        if embedding_service:
            try:
                embedding_service.store_message(
                    user_id=current_user.id,
                    username=current_user.username,
                    conversation_id=conversation_id,
                    message=results_message,
                    role="assistant",
                    metadata={"product_query": final_query}
                )
            except Exception as e:
                print(f"⚠️  Failed to store AI response in Pinecone: {e}")
        
        # NOW store the user's message in Pinecone (after AI response)
        if embedding_service and request.message:
            try:
                embedding_service.store_message(
                    user_id=current_user.id,
                    username=current_user.username,
                    conversation_id=conversation_id,
                    message=request.message,
                    role="user"
                )
            except Exception as e:
                print(f"⚠️  Failed to store user message in Pinecone: {e}")

        return ChatResponse(
            type="results",
            message=results_message,
            conversation_id=conversation_id,
            history=chat_history,
            results=results_data,
            a2ui_content=a2ui_message
        )
        
    else:
        # Just a clarifying question (no FINAL_QUERY yet)
        chat_history.append({"role": "assistant", "content": ai_message})
        
        # Save AI response to DB
        ai_msg_db = models.Chat(
            conversation_id=conversation_id, 
            message=ai_message, 
            role="assistant"
        )
        db.add(ai_msg_db)
        db.commit()
        
        # Store AI response in Pinecone for RAG
        if embedding_service:
            try:
                embedding_service.store_message(
                    user_id=current_user.id,
                    username=current_user.username,
                    conversation_id=conversation_id,
                    message=ai_message,
                    role="assistant"
                )
            except Exception as e:
                print(f"⚠️  Failed to store AI response in Pinecone: {e}")
        
        # NOW store the user's message in Pinecone (after AI response)
        # This prevents the current message from appearing as "past history"
        if embedding_service and request.message:
            try:
                embedding_service.store_message(
                    user_id=current_user.id,
                    username=current_user.username,
                    conversation_id=conversation_id,
                    message=request.message,
                    role="user"
                )
            except Exception as e:
                print(f"⚠️  Failed to store user message in Pinecone: {e}")
        
        return ChatResponse(
            type="question",
            message=ai_message,
            conversation_id=conversation_id,
            history=chat_history
        )

# --- Virtual Try-On Endpoint ---
from fastapi import UploadFile, File, Depends, Response
import time
@app.post("/virtual-try-on")
async def virtual_try_on(
    clothing_image: UploadFile = File(...),
    avatar_image: UploadFile = File(...),
    current_user: models.User = Depends(auth.get_current_user)
):
    """
    Real Virtual Try-On integration with Nano Banana API.
    Forwards user images to the AI service and returns the result.
    """
    print(f"🍌 Virtual Try-On Request from {current_user.username}")
    
    # 1. Configuration - Get these from your .env file or AI Studio dashboard
    NANO_BANANA_API_URL = os.getenv("NANO_BANANA_API_URL", "YOUR_ACTUAL_API_ENDPOINT_HERE")
    NANO_BANANA_API_KEY = os.getenv("NANO_BANANA_API_KEY")

    if not NANO_BANANA_API_URL or "YOUR_ACTUAL" in NANO_BANANA_API_URL:
        print("❌ Error: Nano Banana API URL not configured")
        raise HTTPException(status_code=500, detail="Server misconfiguration: Missing API URL")

    try:
        # 2. Read file contents into memory
        clothing_bytes = await clothing_image.read()
        avatar_bytes = await avatar_image.read()

        # 3. Prepare the request to your AI Studio API
        # We use a timeout of 60s because image generation can be slow
        async with httpx.AsyncClient(timeout=60.0) as client:
            print("🚀 Sending images to Nano Banana API...")
            
            # Construct Multipart Form Data
            # Adjust field names ('clothing', 'avatar') if your API expects specific names
            files = {
                'clothing_image': (clothing_image.filename, clothing_bytes, clothing_image.content_type),
                'avatar_image': (avatar_image.filename, avatar_bytes, avatar_image.content_type)
            }
            
            headers = {}
            if NANO_BANANA_API_KEY:
                headers["Authorization"] = f"Bearer {NANO_BANANA_API_KEY}"
                # Or if it uses x-api-key:
                # headers["x-api-key"] = NANO_BANANA_API_KEY

            # 4. Make the call
            response = await client.post(
                NANO_BANANA_API_URL,
                files=files,
                headers=headers
            )

            # 5. Check response
            if response.status_code != 200:
                print(f"❌ AI API Error: {response.status_code} - {response.text}")
                raise HTTPException(
                    status_code=502, 
                    detail=f"AI Processing Failed: {response.text[:100]}"
                )

            print("✅ Received result from AI")
            
            # 6. Return the generated image bytes directly
            return Response(content=response.content, media_type="image/png")

    except httpx.RequestError as e:
        print(f"❌ Connection Error: {e}")
        raise HTTPException(status_code=503, detail="AI Service Unavailable")
    except Exception as e:
        print(f"❌ Unexpected Error: {e}")
        raise HTTPException(status_code=500, detail="Internal Server Error during processing")

if __name__ == "__main__":
    print("Starting Main API Server (HTTP-based MCP) at http://0.0.0.0:8000")
    uvicorn.run("api_mcp:app", host="0.0.0.0", port=8000, reload=True)

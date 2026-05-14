from sqlalchemy import Column, Integer, String, DateTime, ForeignKey, Text, JSON
from sqlalchemy.orm import relationship
from datetime import datetime
from database import Base

class User(Base):
    __tablename__ = "users"

    id = Column(Integer, primary_key=True, index=True)
    username = Column(String, unique=True, index=True)
    email = Column(String, unique=True, index=True, nullable=True)
    phone_number = Column(String, nullable=True)
    hashed_password = Column(String)

    conversations = relationship("Conversation", back_populates="owner")
    saved_items = relationship("SavedItem", back_populates="owner", cascade="all, delete-orphan")
    preferences = relationship("UserPreference", back_populates="owner", uselist=False, cascade="all, delete-orphan")

class Conversation(Base):
    __tablename__ = "conversations"

    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(Integer, ForeignKey("users.id"))
    title = Column(String, default="New Chat")
    created_at = Column(DateTime, default=datetime.utcnow)

    owner = relationship("User", back_populates="conversations")
    chats = relationship("Chat", back_populates="conversation", cascade="all, delete-orphan")

class Chat(Base):
    __tablename__ = "chats"

    id = Column(Integer, primary_key=True, index=True)
    conversation_id = Column(Integer, ForeignKey("conversations.id"))
    role = Column(String)  # 'user' or 'assistant'
    message = Column(Text)
    image_data = Column(Text, nullable=True)  # Base64-encoded image data
    results = Column(JSON, nullable=True)  # Store search results as JSON
    timestamp = Column(DateTime, default=datetime.utcnow)

    conversation = relationship("Conversation", back_populates="chats")

class SavedItem(Base):
    __tablename__ = "saved_items"

    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(Integer, ForeignKey("users.id"))
    title = Column(String)
    price = Column(String, nullable=True)
    image_url = Column(String, nullable=True)
    url = Column(String)
    source = Column(String)  # 'Amazon' or 'eBay'
    saved_at = Column(DateTime, default=datetime.utcnow)

    owner = relationship("User", back_populates="saved_items")


class UserPreference(Base):
    __tablename__ = "user_preferences"

    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(Integer, ForeignKey("users.id"), unique=True)

    # Fixed preference fields
    device_os = Column(String, nullable=True)            # android | ios | windows | macos
    clothing_size = Column(String, nullable=True)         # XS | S | M | L | XL | XXL
    shoe_size = Column(String, nullable=True)             # free-text e.g. "10", "EU 44"
    gender = Column(String, nullable=True)                # male | female | non-binary | prefer-not-to-say
    favorite_color = Column(String, nullable=True)        # free-text
    condition_preference = Column(String, nullable=True)  # new | used | refurbished | any
    budget_range = Column(String, nullable=True)          # budget | mid-range | premium | no-limit
    custom_notes = Column(Text, nullable=True)            # free-text notes

    # User-defined custom fields stored as JSON: [{"key": "...", "value": "..."}, ...]
    custom_fields = Column(JSON, nullable=True)

    owner = relationship("User", back_populates="preferences")


#!/usr/bin/env python3
"""
Amazon Search Agent - HTTP Server
Provides Amazon product search functionality via Serper.dev Google Shopping API
"""

import os
import sys

if sys.stdout and hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8')

import requests
import uvicorn
from fastapi import FastAPI
from pydantic import BaseModel
from typing import List, Optional
from dotenv import load_dotenv
from pathlib import Path

# Load .env from project root
load_dotenv(Path(__file__).resolve().parent.parent.parent / ".env")

# Initialize FastAPI
app = FastAPI(title="Amazon Search MCP Server")

SERPER_API_KEY = os.environ.get("SERPER_API_KEY")
SERPER_URL = "https://google.serper.dev/shopping"

print(f"Initializing Serper Shopping API... key={'SET' if SERPER_API_KEY else 'MISSING'}")


# ── Request / Response Models ──────────────────────────────────────────────────

class SearchRequest(BaseModel):
    query: str


class ProductResult(BaseModel):
    title: Optional[str] = None
    price: Optional[str] = None
    rating: Optional[str] = None
    url: Optional[str] = None
    image_url: Optional[str] = None


class SearchResponse(BaseModel):
    results: List[ProductResult]
    count: int


# ── Endpoints ──────────────────────────────────────────────────────────────────

@app.get("/health")
async def health_check():
    """Health check endpoint"""
    return {"status": "healthy", "service": "amazon-search-serper"}


@app.post("/search", response_model=SearchResponse)
async def search_amazon(request: SearchRequest):
    """Search for products using Serper Google Shopping (Amazon-biased)"""
    if not SERPER_API_KEY:
        print("✗ SERPER_API_KEY not set")
        return SearchResponse(results=[], count=0)

    # Append "amazon" to bias results toward Amazon listings
    query = f"{request.query} amazon"

    headers = {
        "X-API-KEY": SERPER_API_KEY,
        "Content-Type": "application/json",
    }
    payload = {"q": query, "num": 8}

    try:
        response = requests.post(SERPER_URL, headers=headers, json=payload, timeout=10)
        response.raise_for_status()
        data = response.json()
    except Exception as e:
        print(f"✗ Serper API error: {e}")
        return SearchResponse(results=[], count=0)

    shopping_items = data.get("shopping", [])
    print(f"✓ Serper returned {len(shopping_items)} shopping results")

    results = []
    for item in shopping_items[:4]:
        rating_val = item.get("rating")
        rating_count = item.get("ratingCount")
        rating_str = None
        if rating_val:
            rating_str = f"{rating_val} stars"
            if rating_count:
                rating_str += f" ({rating_count:,} reviews)"

        results.append(ProductResult(
            title=item.get("title"),
            price=item.get("price"),
            rating=rating_str,
            url=item.get("link"),
            image_url=item.get("imageUrl"),
        ))

    return SearchResponse(results=results, count=len(results))


if __name__ == "__main__":
    print("🛒 Starting Amazon Search HTTP Server on port 8003...")
    uvicorn.run(app, host="127.0.0.1", port=8003)

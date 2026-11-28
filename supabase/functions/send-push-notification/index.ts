import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "content-type, x-push-webhook-secret, apikey",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function base64Url(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

function pemToBytes(pem: string): Uint8Array {
  const normalized = pem.replace(/\\n/g, "\n").replace(/\\r/g, "\r");
  let clean = normalized.replace(/-----BEGIN [A-Z ]+-----|-----END [A-Z ]+-----|\s/g, "");
  // Accept standard PEM base64 and URL-safe base64 copied from a secret manager.
  clean = clean.replace(/-/g, "+").replace(/_/g, "/").replace(/=+$/g, "");
  clean += "=".repeat((4 - (clean.length % 4)) % 4);
  const raw = atob(clean);
  return Uint8Array.from(raw, (c) => c.charCodeAt(0));
}
async function firebaseAccessToken(serviceAccount: {
  client_email: string;
  private_key: string;
}): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = base64Url(new TextEncoder().encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claims = base64Url(new TextEncoder().encode(JSON.stringify({
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  })));
  const unsigned = header + "." + claims;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToBytes(serviceAccount.private_key),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = new Uint8Array(await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    key,
    new TextEncoder().encode(unsigned),
  ));
  const assertion = unsigned + "." + base64Url(signature);
  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  const result = await response.json();
  if (!response.ok || !result.access_token) {
    throw new Error("Firebase OAuth token request failed: " + JSON.stringify(result));
  }
  return result.access_token as string;
}


function parseFirebaseServiceAccount(raw: string): { project_id: string; client_email: string; private_key: string } {
  try {
    return JSON.parse(raw);
  } catch {
    // Escape literal newlines inside a copied PEM string before parsing JSON.
    const normalized = raw.replace(
      /("private_key"\s*:\s*")([\s\S]*?)("(?=\s*[,}]))/,
      (_match, prefix, key, suffix) => prefix + key.replace(/\r?\n/g, "\\n").replace(/\r/g, "\\r") + suffix,
    );
    return JSON.parse(normalized);
  }
}
function getServiceRoleKey(): string | null {
  const legacy = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (legacy) return legacy;
  try {
    const keys = JSON.parse(Deno.env.get("SUPABASE_SECRET_KEYS") ?? "{}");
    return typeof keys.default === "string" ? keys.default : null;
  } catch {
    return null;
  }
}

async function adminRest(
  supabaseUrl: string,
  serviceRoleKey: string,
  path: string,
  method = "GET",
  body?: unknown,
): Promise<any> {
  const headers = new Headers({ apikey: serviceRoleKey });
  // Legacy service_role keys are JWTs. New sb_secret keys must be sent on
  // apikey only; putting one in Authorization is rejected by PostgREST.
  if (serviceRoleKey.startsWith("eyJ")) {
    headers.set("Authorization", "Bearer " + serviceRoleKey);
  }
  if (body !== undefined) headers.set("Content-Type", "application/json");
  if (method === "DELETE") headers.set("Prefer", "return=minimal");
  const response = await fetch(`${supabaseUrl}/rest/v1/${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const responseText = await response.text();
  if (!response.ok) {
    throw new Error(`Supabase admin request failed (${response.status}): ${responseText.slice(0, 500)}`);
  }
  if (!responseText) return null;
  return JSON.parse(responseText);
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") {
    return Response.json({ error: "Method not allowed" }, { status: 405, headers: corsHeaders });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = getServiceRoleKey();
  if (!supabaseUrl || !serviceRoleKey) {
    return Response.json({ error: "Push server Supabase credentials are not configured" }, { status: 503, headers: corsHeaders });
  }

  const suppliedSecret = req.headers.get("x-push-webhook-secret");
  let expectedSecret: unknown;
  try {
    expectedSecret = await adminRest(supabaseUrl, serviceRoleKey, "rpc/get_push_webhook_secret", "POST", {});
  } catch (error) {
    console.error("Push webhook secret lookup failed", error);
    return Response.json({ error: "Push webhook authentication is not configured" }, { status: 503, headers: corsHeaders });
  }
  if (typeof expectedSecret !== "string" || expectedSecret.length < 32) {
    return Response.json({ error: "Push webhook authentication is not configured" }, { status: 503, headers: corsHeaders });
  }
  if (!suppliedSecret || suppliedSecret !== expectedSecret) {
    return Response.json({ error: "Unauthorized webhook" }, { status: 401, headers: corsHeaders });
  }

  const serviceAccountRaw = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_JSON");
  const firebaseProjectId = (Deno.env.get("FIREBASE_PROJECT_ID") ?? "kajer-bazar-6e304").trim();
  if (!serviceAccountRaw) {
    return Response.json({ error: "Firebase service account is not configured" }, { status: 503, headers: corsHeaders });
  }

  try {
    const payload = await req.json();
    const record = payload.record ?? payload;
    const recipientId = typeof record.recipient_id === "string" ? record.recipient_id : "";
    const title = typeof record.title === "string" ? record.title.slice(0, 120) : "কাজের বাজার";
    const body = typeof record.body === "string" ? record.body.slice(0, 500) : "";
    if (!recipientId || !body) {
      return Response.json({ error: "Notification recipient or body missing" }, { status: 400, headers: corsHeaders });
    }

    const devices = await adminRest(
      supabaseUrl,
      serviceRoleKey,
      `device_push_tokens?select=id,fcm_token&user_id=eq.${encodeURIComponent(recipientId)}`,
    );
    if (!Array.isArray(devices) || devices.length === 0) {
      return Response.json({ ok: true, sent: 0, reason: "No registered devices" }, { headers: corsHeaders });
    }

    const serviceAccount = parseFirebaseServiceAccount(serviceAccountRaw);
    if (serviceAccount.project_id !== firebaseProjectId || !serviceAccount.client_email || !serviceAccount.private_key) {
      throw new Error("Firebase project mismatch: service-account project_id=" + String(serviceAccount.project_id ?? "missing") + "; configured FIREBASE_PROJECT_ID=" + firebaseProjectId);
    }
    const accessToken = await firebaseAccessToken(serviceAccount);
    const results = await Promise.all(devices.map(async (device) => {
      const response = await fetch(
        `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(firebaseProjectId)}/messages:send`,
        {
          method: "POST",
          headers: {
            authorization: "Bearer " + accessToken,
            "content-type": "application/json",
          },
          body: JSON.stringify({
            message: {
              token: device.fcm_token,
              notification: { title, body },
              data: {
                notification_id: String(record.id ?? ""),
                target_type: String(record.target_type ?? ""),
                target_id: String(record.target_id ?? ""),
              },
              android: { priority: "high", notification: { channel_id: "kajer_bazar_updates" } },
            },
          }),
        },
      );
      const responseBody = await response.text();
      if (!response.ok && (response.status === 404 || response.status === 400) &&
          /UNREGISTERED|registration-token-not-registered|invalid-registration-token/i.test(responseBody)) {
        await adminRest(
          supabaseUrl,
          serviceRoleKey,
          `device_push_tokens?id=eq.${encodeURIComponent(device.id)}`,
          "DELETE",
        );
      }
      return { ok: response.ok, status: response.status };
    }));
    const sent = results.filter((item) => item.ok).length;
    return Response.json({ ok: true, sent, attempted: results.length }, { headers: corsHeaders });
  } catch (error) {
    console.error("Push notification dispatch failed", error);
    return Response.json({ error: "Push notification dispatch failed" }, { status: 500, headers: corsHeaders });
  }
});

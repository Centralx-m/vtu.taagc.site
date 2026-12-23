import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import { getAuth, onAuthStateChanged, createUserWithEmailAndPassword, signInWithEmailAndPassword, sendEmailVerification, sendPasswordResetEmail, signOut, updateProfile, reload } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { getFirestore, doc, setDoc, getDoc, updateDoc, collection, query, orderBy, limit, getDocs, serverTimestamp, addDoc } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";
import { getFunctions, httpsCallable } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-functions.js";

const firebaseConfig = {
  apiKey: "AIzaSyB5OLcbZ8qcdinFHopdYzc8oBRsJ4C0tvA",
  authDomain: "devadvance.firebaseapp.com",
  projectId: "devadvance",
  storageBucket: "devadvance.firebasestorage.app",
  messagingSenderId: "635114489796"
};
const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
const functions = getFunctions(app, "europe-west1");
const $ = (s) => document.querySelector(s);
const show = (el, message, type="") => { el.textContent=message; el.className="notice"+(type?" "+type:""); };
const errorText = (e) => ({ "auth/email-already-in-use":"This email already has an account.","auth/invalid-credential":"Email or password is incorrect.","auth/weak-password":"Choose a stronger password (at least 6 characters).","auth/invalid-email":"Enter a valid email address.","auth/user-not-found":"No account was found for this email address.","auth/too-many-requests":"Too many attempts. Wait a little and try again.","permission-denied":"Your account is not allowed to perform this action." }[e.code] || e.message || "Something went wrong. Please try again.");
let currentUser=null;

$("#year").textContent=new Date().getFullYear();
document.querySelectorAll("[data-tab]").forEach(b=>b.addEventListener("click",()=>{document.querySelectorAll("[data-tab]").forEach(x=>x.classList.toggle("active",x===b));$("#login-form").classList.toggle("hidden",b.dataset.tab!=="login");$("#register-form").classList.toggle("hidden",b.dataset.tab!=="register");$("#auth-message").classList.add("hidden")}));
$("#login-form").addEventListener("submit",async e=>{e.preventDefault();const f=e.currentTarget;const b=f.querySelector("button");b.disabled=true;try{await signInWithEmailAndPassword(auth,f.email.value.trim(),f.password.value);f.reset()}catch(err){show($("#auth-message"),errorText(err),"error")}finally{b.disabled=false}});
$("#register-form").addEventListener("submit",async e=>{e.preventDefault();const f=e.currentTarget,b=f.querySelector("button");b.disabled=true;try{const name=f.fullName.value.trim();const cred=await createUserWithEmailAndPassword(auth,f.email.value.trim(),f.password.value);await updateProfile(cred.user,{displayName:name});await setDoc(doc(db,"customers",cred.user.uid),{uid:cred.user.uid,fullName:name,email:cred.user.email,emailVerified:false,accountStatus:"active",createdAt:serverTimestamp(),updatedAt:serverTimestamp()});await sendEmailVerification(cred.user);show($("#auth-message"),"Account created. Check your email and verify your address before using the customer portal.","success");f.reset()}catch(err){show($("#auth-message"),errorText(err),"error")}finally{b.disabled=false}});
$("#logout").addEventListener("click",()=>signOut(auth));
$("#forgot-password").addEventListener("click",async()=>{const email=$("#login-form").email.value.trim();if(!email){show($("#auth-message"),"Enter your email address above first, then choose Forgot password.","error");$("#login-form").email.focus();return}const button=$("#forgot-password");button.disabled=true;try{await sendPasswordResetEmail(auth,email);show($("#auth-message"),"Password reset email sent. Check your inbox and spam folder.","success")}catch(err){show($("#auth-message"),errorText(err),"error")}finally{button.disabled=false}});

document.querySelectorAll("[data-page]").forEach(b=>b.addEventListener("click",()=>openPage(b.dataset.page)));
document.querySelectorAll("[data-service]").forEach(b=>b.addEventListener("click",()=>{openPage("services");$("#service-select").value=b.dataset.service;toggleServiceFields()}));
$("#service-select").addEventListener("change",toggleServiceFields);
function toggleServiceFields(){
  const service=$("#service-select").value;
  const mobile=["Airtime","Mobile data"].includes(service);
  const electricity=service==="Electricity";
  const tv=service==="TV subscriptions";
  $("#network-wrap").classList.toggle("hidden",!mobile);
  $("#provider-wrap").classList.toggle("hidden",!tv);
  $("#meter-wrap").classList.toggle("hidden",!electricity);
  $("#network-wrap select").required=mobile;
  $("#provider-wrap select").required=tv;
  $("#meter-wrap select").required=electricity;
  const config={
    "Airtime":["Airtime top-up","Enter the mobile number and amount for this airtime test request.","Mobile phone number","Enter mobile number"],
    "Mobile data":["Mobile data bundle","Choose a network and enter the mobile number and request amount.","Mobile phone number","Enter mobile number"],
    "Electricity":["Electricity bill","Choose the meter type and enter the meter account number.","Meter / account number","Enter meter number"],
    "TV subscriptions":["TV subscription","Choose your TV provider and enter the smartcard or IUC number.","Smartcard / IUC number","Enter decoder number"]
  }[service];
  $("#service-form-title").textContent=config[0];
  $("#service-form-description").textContent=config[1];
  $("#recipient-label").textContent=config[2];
  $("#recipient-input").placeholder=config[3];
}
function openPage(name){if(name==="admin"&&!isStaff)return;document.querySelectorAll(".nav-btn").forEach(b=>b.classList.toggle("active",b.dataset.page===name));document.querySelectorAll(".page").forEach(p=>p.classList.toggle("hidden",p.id!=="page-"+name));if(name==="overview"||name==="history")loadHistory();if(name==="notifications")loadNotifications();if(name==="profile")loadProfile();if(name==="admin")loadAdminRequests()}
async function loadProfile(){if(!currentUser)return;const s=await getDoc(doc(db,"customers",currentUser.uid));const d=s.data()||{};$("#profile-form").fullName.value=d.fullName||currentUser.displayName||"";$("#profile-form").email.value=currentUser.email||""}
function statusLabel(status){return ({received_test_request:"Received · Test mode",pending:"Pending",processing:"Processing",completed:"Completed",failed:"Failed",cancelled:"Cancelled"})[status]||String(status||"Status unavailable").replaceAll("_"," ")}
function formatRequestDate(value){if(!value)return "Date unavailable";const date=typeof value.toDate==="function"?value.toDate():new Date(value);return Number.isNaN(date.getTime())?"Date unavailable":new Intl.DateTimeFormat("en-NG",{dateStyle:"medium",timeStyle:"short"}).format(date)}
function requestMarkup(docSnap){const x=docSnap.data();const status=String(x.status||"unknown");return `<div class="list-item request-item"><div class="request-main"><strong>${escapeHtml(x.service||"Service request")}</strong><div class="small">${escapeHtml(x.recipient||"")} · ${escapeHtml(formatRequestDate(x.createdAt))}</div><div class="small request-reference">Ref: ${escapeHtml(docSnap.id)}</div></div><div class="request-side"><strong>₦${Number(x.amount||0).toLocaleString("en-NG")}</strong><span class="request-status status-${escapeHtml(status)}">${escapeHtml(statusLabel(status))}</span><button class="btn ghost view-request" type="button" data-request-id="${escapeHtml(docSnap.id)}">View details</button></div></div>`}
async function loadHistory(){const el=$("#history-list");el.textContent="Loading…";try{const q=query(collection(db,"customers",currentUser.uid,"serviceRequests"),orderBy("createdAt","desc"),limit(30));const snap=await getDocs(q);el.innerHTML=snap.empty?"No service requests yet.":snap.docs.map(requestMarkup).join("");const count=$("#dashboard-request-count");if(count)count.textContent=String(snap.size);const pending=$("#dashboard-pending-count");if(pending)pending.textContent=String(snap.docs.filter(d=>["pending","processing","received_test_request"].includes(d.data().status)).length);const latest=$("#dashboard-latest");if(latest)latest.innerHTML=snap.empty?"No requests submitted yet.":snap.docs.slice(0,3).map(requestMarkup).join("")}catch(e){el.textContent=errorText(e);const latest=$("#dashboard-latest");if(latest)latest.textContent="Activity summary is temporarily unavailable."}}

let staffRole=null;
let isStaff=false;
let canUpdateRequests=false;
let canManageStaff=false;
const ADMIN_STATUSES=["pending","processing","completed","failed","cancelled"];
function adminStatusOptions(selected){
  return ADMIN_STATUSES.map(status=>`<option value="${status}" ${selected===status?"selected":""}>${escapeHtml(statusLabel(status))}</option>`).join("");
}
async function loadAdminRequests(){
  if(!currentUser||!isStaff)return;
  const list=$("#admin-request-list");list.textContent="Loading requests…";
  const message=$("#admin-message");message.classList.add("hidden");
  try{
    const call=httpsCallable(functions,"listAdminServiceRequests");
    const result=await call({limit:40,status:$("#admin-status-filter").value});
    const requests=result.data.requests||[];
    list.innerHTML=requests.length?requests.map(item=>`
      <article class="admin-request" data-admin-request="${escapeHtml(item.requestId)}" data-admin-uid="${escapeHtml(item.uid)}">
        <div class="admin-request-summary">
          <div><strong>${escapeHtml(item.service||"Service request")}</strong><div class="small muted">${escapeHtml(item.recipient||"")} · ${escapeHtml(formatRequestDate(item.createdAt))}</div><div class="small request-reference">Ref: ${escapeHtml(item.requestId)}</div><div class="small request-reference">Customer: ${escapeHtml(item.uid)}</div></div>
          <div class="admin-request-meta"><strong>₦${Number(item.amount||0).toLocaleString("en-NG")}</strong><span class="request-status">${escapeHtml(statusLabel(item.status))}</span></div>
        </div>
        ${canUpdateRequests?`<div class="admin-update-row"><label>New status<select class="admin-next-status">${adminStatusOptions(item.status)}</select></label><label>Internal status note<input class="admin-note" maxlength="500" placeholder="Optional note for the status history"></label><button class="btn primary admin-update" type="button">Save status</button></div>`:`<p class="small muted">Read-only access · contact an administrator for status changes.</p>`}
        <div class="small muted admin-history-count">${Array.isArray(item.statusHistory)?item.statusHistory.length:0} recorded status update(s)</div>
      </article>`).join(""):"No requests match this filter.";
  }catch(err){list.textContent=errorText(err)}
}

async function loadStaffDirectory(){
  if(!currentUser||!(staffRole==="admin"||staffRole==="super_admin"))return;
  const list=$("#staff-list");list.textContent="Loading staff directory…";
  try{
    const call=httpsCallable(functions,"listStaffAccess");
    const result=await call({});
    const staff=result.data.staff||[];
    list.innerHTML=staff.length?staff.map(person=>`<article class="staff-item"><div><strong>${escapeHtml(person.displayName||person.email||person.uid)}</strong><div class="small muted">${escapeHtml(person.email||person.uid)}</div><div class="small muted">${escapeHtml(person.uid)}</div></div><div><span class="request-status">${escapeHtml(person.role||"No role")}</span><span class="small muted">${person.active?"Active":"Inactive"}</span></div></article>`).join(""):"No staff accounts have been assigned yet.";
  }catch(err){list.textContent=errorText(err)}
}
$("#staff-refresh").addEventListener("click",loadStaffDirectory);
$("#staff-access-form").addEventListener("submit",async event=>{
  event.preventDefault();if(staffRole!=="super_admin")return;
  const form=event.currentTarget;const data=new FormData(form);
  const uid=String(data.get("uid")||"").trim();const selected=String(data.get("role")||"");
  const role=selected==="remove"?null:selected;
  const button=form.querySelector("button[type=submit]");button.disabled=true;button.textContent="Saving…";
  try{
    const call=httpsCallable(functions,"setStaffAccess");
    const result=await call({uid,role});
    show($("#admin-message"),result.data.message,"success");form.reset();await loadStaffDirectory();
  }catch(err){show($("#admin-message"),errorText(err),"error")}
  finally{button.disabled=false;button.textContent="Save staff access"}
});

$("#admin-refresh").addEventListener("click",loadAdminRequests);
$("#admin-status-filter").addEventListener("change",loadAdminRequests);
$("#admin-request-list").addEventListener("click",async event=>{
  const button=event.target.closest(".admin-update");if(!button||!canUpdateRequests)return;
  const card=button.closest("[data-admin-request]");const select=card.querySelector(".admin-next-status");const note=card.querySelector(".admin-note");
  button.disabled=true;button.textContent="Saving…";
  try{
    const call=httpsCallable(functions,"updateAdminServiceRequestStatus");
    const result=await call({uid:card.dataset.adminUid,requestId:card.dataset.adminRequest,status:select.value,note:note.value.trim()});
    show($("#admin-message"),result.data.message+" ("+result.data.requestId+")","success");
    await loadAdminRequests();
  }catch(err){show($("#admin-message"),errorText(err),"error");button.disabled=false;button.textContent="Save status"}
});

$("#notification-list").addEventListener("click",async e=>{const button=e.target.closest("[data-notification-id]");if(!button||!currentUser)return;button.disabled=true;try{await updateDoc(doc(db,"customers",currentUser.uid,"notifications",button.dataset.notificationId),{isRead:true,readAt:serverTimestamp()});await loadNotifications()}catch(err){button.disabled=false;show($("#notification-list"),errorText(err),"error")}});
function detailField(label,value){return `<div class="detail-field"><span class="small muted">${escapeHtml(label)}</span><strong>${escapeHtml(value??"Not provided")}</strong></div>`}
async function showRequestDetails(requestId){
  if(!currentUser||!requestId)return;
  const panel=$("#request-detail"),content=$("#detail-content");
  panel.classList.remove("hidden");content.textContent="Loading request details…";
  panel.scrollIntoView({behavior:"smooth",block:"start"});
  try{
    const snap=await getDoc(doc(db,"customers",currentUser.uid,"serviceRequests",requestId));
    if(!snap.exists()){content.textContent="This request could not be found.";return}
    const x=snap.data();const status=String(x.status||"unknown");
    $("#detail-title").textContent=x.service||"Service request";
    const fields=[
      detailField("Reference",snap.id),
      detailField("Service",x.service),
      detailField("Recipient / account",x.recipient),
      detailField("Amount", "₦"+Number(x.amount||0).toLocaleString("en-NG")),
      detailField("Network",x.network||"—"),
      detailField("TV provider",x.provider||"—"),
      detailField("Meter type",x.meterType||"—"),
      detailField("Submitted",formatRequestDate(x.createdAt)),
      detailField("Current status",statusLabel(status))
    ].join("");
    const history=Array.isArray(x.statusHistory)?x.statusHistory:[];
    const timeline=history.length?history.map(item=>`<li><strong>${escapeHtml(statusLabel(item.status))}</strong><span class="small muted">${escapeHtml(formatRequestDate(item.at))}</span>${item.note?`<p class="small">${escapeHtml(item.note)}</p>`:""}</li>`).join(""):`<li><strong>${escapeHtml(statusLabel(status))}</strong><span class="small muted">${escapeHtml(formatRequestDate(x.createdAt))}</span><p class="small muted">Initial recorded status. No additional status updates have been recorded.</p></li>`;
    content.innerHTML=`<div class="detail-grid">${fields}</div><h4>Status history</h4><ol class="status-timeline">${timeline}</ol><div class="notice info">TEST MODE — this record does not confirm payment or service delivery.</div>`;
  }catch(err){content.textContent=errorText(err)}
}
$("#app-view").addEventListener("click",e=>{const button=e.target.closest("[data-request-id]");if(button){openPage("history");showRequestDetails(button.dataset.requestId)}});
$("#close-request-detail").addEventListener("click",()=>{$("#request-detail").classList.add("hidden");$("#history-list").scrollIntoView({behavior:"smooth",block:"start"})});
async function loadNotifications(){const el=$("#notification-list");el.textContent="Loading…";try{const snap=await getDocs(query(collection(db,"customers",currentUser.uid,"notifications"),orderBy("createdAt","desc"),limit(50)));const unread=snap.docs.filter(d=>!d.data().isRead).length;$("#unread-count").textContent=unread?String(unread):"";el.innerHTML=snap.empty?"No notifications yet.":snap.docs.map(d=>{const x=d.data();return `<div class="list-item"><div><strong>${escapeHtml(x.title||"Notification")}</strong><div class="small">${escapeHtml(x.message||"")}</div></div><div class="notification-actions"><span class="small">${x.isRead?"Read":"New"}</span>${x.isRead?"":`<button class="btn ghost mark-read" type="button" data-notification-id="${escapeHtml(d.id)}">Mark read</button>`}</div></div>`}).join("")}catch(e){el.textContent=errorText(e)}}
function escapeHtml(s){return String(s).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
let pendingServiceRequest=null;
function reviewRow(label,value){const dt=document.createElement("dt");dt.textContent=label;const dd=document.createElement("dd");dd.textContent=String(value);const fragment=document.createDocumentFragment();fragment.append(dt,dd);$("#review-details").append(fragment)}
function showRequestReview(data){
  pendingServiceRequest=data;
  const details=$("#review-details");details.replaceChildren();
  reviewRow("Service",data.service);
  if(data.network)reviewRow("Network",data.network);
  if(data.provider)reviewRow("TV provider",data.provider);
  if(data.meterType)reviewRow("Meter type",data.meterType);
  reviewRow("Recipient / account",data.recipient);
  reviewRow("Amount","₦"+data.amount.toLocaleString("en-NG"));
  $("#service-form").classList.add("hidden");
  $("#request-review").classList.remove("hidden");
  $("#service-message").classList.add("hidden");
  $("#confirm-request").disabled=false;
  $("#confirm-request").textContent="Confirm test request";
  $("#request-review").scrollIntoView({behavior:"smooth",block:"start"});
}
function editServiceRequest(){
  pendingServiceRequest=null;
  $("#request-review").classList.add("hidden");
  $("#service-form").classList.remove("hidden");
}
$("#edit-request").addEventListener("click",editServiceRequest);
$("#confirm-request").addEventListener("click",async()=>{
  if(!pendingServiceRequest||!currentUser||!currentUser.emailVerified)return;
  const button=$("#confirm-request");button.disabled=true;button.textContent="Submitting…";
  try{
    const call=httpsCallable(functions,"createTestServiceRequest");
    const result=await call(pendingServiceRequest);
    $("#request-review").classList.add("hidden");
    $("#service-form").classList.remove("hidden");
    show($("#service-message"),result.data.message+" Reference: "+result.data.requestId,"success");
    $("#service-form").reset();toggleServiceFields();pendingServiceRequest=null;
    await loadHistory();
  }catch(err){
    show($("#service-message"),errorText(err),"error");
    button.disabled=false;button.textContent="Try confirmation again";
  }
});
$("#service-form").addEventListener("submit",e=>{
  e.preventDefault();
  const f=e.currentTarget;
  if(!f.reportValidity())return;
  const service=f.service.value;
  const data={service,recipient:f.recipient.value.trim(),amount:Number(f.amount.value),network:["Airtime","Mobile data"].includes(service)?f.network.value:"",provider:service==="TV subscriptions"?f.provider.value:"",meterType:service==="Electricity"?f.meterType.value:""};
  showRequestReview(data);
});
$("#support-form").addEventListener("submit",async e=>{e.preventDefault();const f=e.currentTarget,b=f.querySelector("button");b.disabled=true;try{await addDoc(collection(db,"customers",currentUser.uid,"supportRequests"),{uid:currentUser.uid,email:currentUser.email,category:f.category.value,subject:f.subject.value.trim(),message:f.message.value.trim(),status:"open",createdAt:serverTimestamp()});show($("#support-message"),"Your support message has been submitted.","success");f.reset()}catch(err){show($("#support-message"),errorText(err),"error")}finally{b.disabled=false}});
$("#profile-form").addEventListener("submit",async e=>{e.preventDefault();try{const name=e.currentTarget.fullName.value.trim();await updateDoc(doc(db,"customers",currentUser.uid),{fullName:name,updatedAt:serverTimestamp()});await updateProfile(currentUser,{displayName:name});show($("#profile-message"),"Profile updated.","success");$("#welcome-title").textContent="Welcome, "+name}catch(err){show($("#profile-message"),errorText(err),"error")}});
onAuthStateChanged(auth,async user=>{currentUser=user;staffRole=null;isStaff=false;canUpdateRequests=false;canManageStaff=false;if(user){try{const token=await user.getIdTokenResult(true);const claims=token.claims||{};staffRole=claims.super_admin===true?"super_admin":(claims.admin===true||claims.staffRole==="admin"?"admin":(claims.staffRole==="operations"?"operations":(claims.staffRole==="support"?"support":null)));isStaff=!!staffRole;canUpdateRequests=["super_admin","admin","operations"].includes(staffRole);canManageStaff=staffRole==="super_admin"}catch{staffRole=null}}$("#admin-nav").classList.toggle("hidden",!isStaff);$("#admin-staff-panel").classList.toggle("hidden",!(staffRole==="admin"||staffRole==="super_admin"));$("#staff-access-form").classList.toggle("hidden",!canManageStaff);const verified=!!user?.emailVerified;$("#auth-view").classList.toggle("hidden",verified);$("#app-view").classList.toggle("hidden",!verified);$("#logout").classList.toggle("hidden",!user);$("#user-label").textContent=user?.email||"";if(user&&!verified){show($("#auth-message"),"Please verify your email address before accessing the customer portal. Check your inbox, then sign in again. You can resend the verification email below.","error");const old=$("#resend-verification");if(old)old.remove();const btn=document.createElement("button");btn.id="resend-verification";btn.className="btn primary full";btn.textContent="Resend verification email";btn.onclick=async()=>{try{await sendEmailVerification(user);show($("#auth-message"),"Verification email sent. Check your inbox and spam folder.","success")}catch(e){show($("#auth-message"),errorText(e),"error")}};$("#auth-message").after(btn);const check=document.createElement("button");check.id="check-verification";check.className="btn ghost full";check.textContent="I have verified my email — check again";check.onclick=async()=>{try{await reload(user);if(user.emailVerified){window.location.reload()}else{show($("#auth-message"),"Email verification is not detected yet. Open the verification link in your inbox, then try again.","error")}}catch(e){show($("#auth-message"),errorText(e),"error")}};btn.after(check)}else if(verified){const old=$("#resend-verification");if(old)old.remove();try{const snap=await getDoc(doc(db,"customers",user.uid));const name=snap.data()?.fullName||user.displayName||"there";$("#welcome-title").textContent="Welcome, "+name;openPage(new URLSearchParams(window.location.search).get("app")==="admin"&&isStaff?"admin":"overview")}catch(e){show($("#auth-message"),errorText(e),"error")}}});
toggleServiceFields();
const installButton=$("#install-app");
let installPrompt=null;
window.addEventListener("beforeinstallprompt",event=>{event.preventDefault();installPrompt=event;if(installButton)installButton.classList.remove("hidden")});
installButton?.addEventListener("click",async()=>{if(!installPrompt)return;installPrompt.prompt();await installPrompt.userChoice;installPrompt=null;installButton.classList.add("hidden")});
window.addEventListener("appinstalled",()=>{installPrompt=null;installButton?.classList.add("hidden")});
if("serviceWorker" in navigator){window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js").catch(()=>{}))}
# AWS Amplify Setup Guide for SmartScan

## Prerequisites

1. **Install Node.js and npm** (if not already installed)
   - Download from: https://nodejs.org/
   - Verify installation: `node --version` and `npm --version`

2. **Install AWS Amplify CLI**
   ```bash
   npm install -g @aws-amplify/cli
   ```

3. **Configure AWS Amplify with your AWS account**
   ```bash
   amplify configure
   ```
   - This will open AWS Console in your browser
   - Create an IAM user with AdministratorAccess-Amplify permissions
   - Copy the Access Key ID and Secret Access Key
   - Return to terminal and paste the credentials

## Step-by-Step Setup

### 1. Initialize Amplify Project

Open terminal in your project root directory (`SmartScan2/`) and run:

```bash
amplify init
```

**Configuration prompts:**
- Enter a name for the project: `smartscan` (or press Enter for default)
- Initialize the project with the above configuration?: `Y`
- Select the authentication method: `AWS profile`
- Please choose the profile you want to use: Select your configured profile

### 2. Add Authentication (AWS Cognito)

```bash
amplify add auth
```

**Configuration prompts:**
- Do you want to use the default authentication and security configuration?: `Default configuration`
- How do you want users to be able to sign in?: `Username`
- Do you want to configure advanced settings?: `No, I am done.`

### 3. Add Storage (AWS S3)

```bash
amplify add storage
```

**Configuration prompts:**
- Select from one of the below mentioned services: `Content (Images, audio, video, etc.)`
- Provide a friendly name for your resource: `smartscanstorage` (or press Enter)
- Provide bucket name: Press Enter for default
- Who should have access?: `Auth and guest users`
- What kind of access do you want for Authenticated users?
  - Use **Space** to select: `create/update`, `read`, `delete`
  - Press Enter
- What kind of access do you want for Guest users?
  - Use **Space** to select: `create/update`, `read`
  - Press Enter

### 4. Deploy to AWS Cloud

```bash
amplify push
```

**Configuration prompts:**
- Are you sure you want to continue?: `Y`

⏱️ **This process takes 5-10 minutes.** Amplify will:
- Create CloudFormation stack
- Set up Cognito User Pool
- Create S3 bucket
- Configure IAM roles and policies
- Generate configuration files

### 5. Verify Setup

After `amplify push` completes successfully, check that these files were created:

- `app/src/main/res/raw/amplifyconfiguration.json`
- `app/src/main/res/raw/awsconfiguration.json`

If these files are missing, run:
```bash
amplify pull
```

## Optional: Set up API Gateway (for displaying uploaded images)

If you want to display uploaded images in the app, you need to create a Lambda function and API Gateway:

### 1. Create Lambda Function

1. Go to AWS Lambda Console
2. Create function: `GetNotes`
3. Runtime: Python 3.x
4. Add code to list S3 objects and return JSON
5. Add S3 read permissions to Lambda role

### 2. Create API Gateway

1. Go to API Gateway Console
2. Create REST API
3. Create resource and GET method
4. Integrate with Lambda function
5. Enable CORS
6. Deploy API

### 3. Update HTML File

Copy the API Gateway URL and update in `home_dashboard.html`:

```javascript
const API_URL = "https://YOUR-API-ID.execute-api.REGION.amazonaws.com/default/GetNotes";
```

## Testing

1. Build and run the app on Android device
2. Grant camera permission
3. Take a photo
4. Check AWS S3 Console to verify upload
5. Check CloudWatch Logs for any errors

## Troubleshooting

### Error: "Amplify has not been configured"
- Make sure `amplifyconfiguration.json` exists in `app/src/main/res/raw/`
- Clean and rebuild the project

### Error: "Access Denied" when uploading
- Check IAM permissions for guest users
- Verify S3 bucket policy allows guest uploads

### Error: "Network error"
- Check INTERNET permission in AndroidManifest.xml
- Verify device has internet connection

## Useful Commands

```bash
# Check Amplify status
amplify status

# View current configuration
amplify console

# Remove all Amplify resources (WARNING: destructive)
amplify delete

# Update cloud resources after local changes
amplify push

# Pull latest cloud configuration
amplify pull
```

## Cost Considerations

AWS Free Tier includes:
- **S3**: 5GB storage, 20,000 GET requests, 2,000 PUT requests per month
- **Cognito**: 50,000 monthly active users
- **Lambda**: 1M free requests per month

For a course demo, you should stay well within free tier limits.
